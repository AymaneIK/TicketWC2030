package com.university.ticketbooking.service;

import com.university.ticketbooking.concurrency.AdmissionGate;
import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.exception.ResourceNotFoundException;
import com.university.ticketbooking.model.*;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.EventSeatRepository;
import com.university.ticketbooking.repository.ReservationItemRepository;
import com.university.ticketbooking.repository.ReservationRepository;
import com.university.ticketbooking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private static final int MAX_SEATS_PER_USER = 4;

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventSeatRepository eventSeatRepository;
    private final ReservationRepository reservationRepository;
    private final TicketService ticketService;
    private final ReservationItemRepository reservationItemRepository;
    private final ApplicationEventPublisher publisher;
    private final AdmissionGate admissionGate;
    private final long holdDurationMinutes;

    public BookingService(UserRepository userRepository,
                          EventRepository eventRepository,
                          EventSeatRepository eventSeatRepository,
                          ReservationRepository reservationRepository,
                          TicketService ticketService,
                          ReservationItemRepository reservationItemRepository,
                          ApplicationEventPublisher publisher,
                          AdmissionGate admissionGate,
                          @Value("${booking.hold-duration-minutes}") long holdDurationMinutes) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.reservationRepository = reservationRepository;
        this.ticketService = ticketService;
        this.reservationItemRepository = reservationItemRepository;
        this.publisher = publisher;
        this.admissionGate = admissionGate;
        this.holdDurationMinutes = holdDurationMinutes;
    }

    // ------------------------------------------------------------------
    // CREATION : tout ou rien, dans une seule transaction
    // ------------------------------------------------------------------
    @Transactional
    public Reservation createReservation(Long userId, Long eventId, List<Long> eventSeatIds) {
        if (eventSeatIds == null || eventSeatIds.isEmpty()) {
            throw new BusinessException("Aucune place selectionnee");
        }
        List<Long> ids = eventSeatIds.stream().distinct().toList();
        holdAdmissionUntilCompletion(userId); // 403 si pas admis

        // 1. Utilisateur et evenement existent
        User user = userRepository.findByIdForUpdate(userId) // verrou utilisateur
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + userId));
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Evenement introuvable : " + eventId));

        // 2. Evenement publie
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new BusinessException("L'evenement n'est pas ouvert a la reservation");
        }

        // Maximum 4 places par utilisateur et par evenement (reservations en attente + confirmees)
        long alreadyReserved = reservationItemRepository.countSeats(userId, eventId,
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED));
        if (alreadyReserved + ids.size() > MAX_SEATS_PER_USER) {
            throw new BusinessException("Maximum " + MAX_SEATS_PER_USER + " places par utilisateur pour cet evenement"
                    + " (deja reservees : " + alreadyReserved + ")");
        }

        // Verrou PESSIMISTIC_WRITE : si un autre thread detient deja ces lignes, on attend son commit.
        // Les statuts lus ci-dessous sont donc toujours a jour.
        List<EventSeat> seats = eventSeatRepository.findAllByIdForUpdate(ids);

        // 3. Tous les sieges existent et appartiennent a l'evenement
        if (seats.size() != ids.size()) {
            throw new ResourceNotFoundException("Certaines places demandees n'existent pas");
        }
        boolean foreignSeat = seats.stream().anyMatch(s -> !s.getEvent().getId().equals(eventId));
        if (foreignSeat) {
            throw new BusinessException("Certaines places n'appartiennent pas a cet evenement");
        }

        // 4 + 10. Tous disponibles, sinon on refuse tout (aucune reservation partielle)
        List<String> unavailable = seats.stream()
                .filter(s -> s.getStatus() != SeatStatus.AVAILABLE)
                .map(s -> s.getSeat().getLabel())
                .toList();
        if (!unavailable.isEmpty()) {
            throw new BusinessException("Places indisponibles : " + unavailable);
        }

        // 5. Reservation PENDING avec duree limitee
        Reservation reservation = new Reservation(user, event,
                LocalDateTime.now().plusMinutes(holdDurationMinutes));

        for (EventSeat seat : seats) {
            // 6 + 7. Un item par siege, prix copie
            reservation.addItem(new ReservationItem(reservation, seat, seat.getPrice()));
            // 8. Siege HELD
            seat.setStatus(SeatStatus.HELD);
        }

        // 9. Enregistrement (les items sont enregistres par cascade, les sieges par dirty checking)
        Reservation saved = reservationRepository.save(reservation);
        publishSeatsChanged(saved, SeatStatus.HELD);
        return saved;
    }

    // ------------------------------------------------------------------
    // CONFIRMATION : PENDING -> CONFIRMED, sieges SOLD, tickets generes
    // ------------------------------------------------------------------
    @Transactional
    public Reservation confirmReservation(Long reservationId) {
        Reservation reservation = lockReservation(reservationId);
        holdAdmissionUntilCompletion(reservation.getUser().getId());

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new BusinessException("Seule une reservation PENDING peut etre confirmee (statut : "
                    + reservation.getStatus() + ")");
        }
        if (reservation.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException("La reservation a expire");
        }

        setSeatsStatus(reservation, SeatStatus.SOLD);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        ticketService.generateTickets(reservation);

        publishSeatsChanged(reservation, SeatStatus.SOLD);
        return reservation;
    }

    /** Confirmation avec code promo (MAROC10 : -10 % sur le total). */
    @Transactional
    public Reservation confirmReservation(Long reservationId, String promo) {
        Reservation reservation = confirmReservation(reservationId);
        if (promo != null && !promo.isBlank()) {
            if (!"MAROC10".equalsIgnoreCase(promo.trim())) {
                throw new BusinessException("Code promo inconnu");
            }
            reservation.applyDiscount(new java.math.BigDecimal("0.90"));
        }
        return reservation;
    }

    // ------------------------------------------------------------------
    // ANNULATION : PENDING ou CONFIRMED -> CANCELLED, sieges AVAILABLE
    // ------------------------------------------------------------------
    @Transactional
    public Reservation cancelReservation(Long reservationId) {
        Reservation reservation = lockReservation(reservationId);

        ReservationStatus status = reservation.getStatus();
        if (status != ReservationStatus.PENDING && status != ReservationStatus.CONFIRMED) {
            throw new BusinessException("Impossible d'annuler une reservation " + status);
        }
        if (status == ReservationStatus.CONFIRMED) {
            ticketService.cancelTickets(reservation);
        }

        setSeatsStatus(reservation, SeatStatus.AVAILABLE);
        reservation.setForResale(false);
        reservation.setStatus(ReservationStatus.CANCELLED);

        publishSeatsChanged(reservation, SeatStatus.AVAILABLE);
        return reservation;
    }

    // ------------------------------------------------------------------
    // EXPIRATION : PENDING -> EXPIRED, sieges AVAILABLE (idempotent)
    // ------------------------------------------------------------------
    @Transactional
    public Reservation expireReservation(Long reservationId) {
        Reservation reservation = lockReservation(reservationId);

        // Si elle a ete confirmee ou annulee entre-temps, on ne touche a rien.
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            return reservation;
        }

        setSeatsStatus(reservation, SeatStatus.AVAILABLE);
        reservation.setStatus(ReservationStatus.EXPIRED);

        publishSeatsChanged(reservation, SeatStatus.AVAILABLE);
        return reservation;
    }

    /**
     * Ids des reservations PENDING dont la duree est depassee.
     * Le scheduler (etape 6) appellera expireReservation(id) pour chacune : une transaction par reservation.
     */
    @Transactional(readOnly = true)
    public List<Long> getOverdueReservationIds() {
        return reservationRepository
                .findByStatusAndExpiresAtBefore(ReservationStatus.PENDING, LocalDateTime.now())
                .stream()
                .map(Reservation::getId)
                .toList();
    }

    @Transactional
    public Reservation toggleResale(Long reservationId) {
        Reservation reservation = lockReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new BusinessException("Seule une reservation confirmee peut etre mise en revente");
        }
        reservation.setForResale(!reservation.isForResale());
        return reservation;
    }

    @Transactional(readOnly = true)
    public List<Reservation> getResaleListings() {
        return reservationRepository.findByStatusAndForResaleTrueOrderByCreatedAtDesc(ReservationStatus.CONFIRMED);
    }

    @Transactional
    public Reservation buyResale(Long reservationId, Long buyerUserId) {
        Reservation reservation = lockReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED || !reservation.isForResale()) {
            throw new BusinessException("Ce billet n'est plus disponible a la revente");
        }
        User buyer = userRepository.findById(buyerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + buyerUserId));
        if (reservation.getUser().getId().equals(buyerUserId)) {
            throw new BusinessException("Vous ne pouvez pas acheter votre propre billet");
        }
        reservation.transferTo(buyer);
        return reservation;
    }

    // ------------------------------------------------------------------
    // CONSULTATION
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public Reservation getReservation(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation introuvable : " + reservationId));
    }

    @Transactional(readOnly = true)
    public List<Reservation> getUserReservations(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("Utilisateur introuvable : " + userId);
        }
        return reservationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    // ------------------------------------------------------------------
    // Methodes privees
    // ------------------------------------------------------------------

    /**
     * Verifie l'admission et garde le permis reserve jusqu'a la fin de la transaction
     * (commit ou rollback) : il ne peut pas etre donne a un autre utilisateur au milieu.
     */
    private void holdAdmissionUntilCompletion(Long userId) {
        AdmissionGate.Lease lease = admissionGate.enter(userId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean readOnly) {
                lease.beginCommit(); // admission expiree : rollback
            }

            @Override
            public void afterCompletion(int status) {
                lease.close();
            }
        });
    }

    /** Charge la reservation avec un verrou : doit etre le premier acces en base de la transaction. */
    private Reservation lockReservation(Long reservationId) {
        return reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation introuvable : " + reservationId));
    }

    private void setSeatsStatus(Reservation reservation, SeatStatus status) {
        reservation.getItems().forEach(item -> item.getEventSeat().setStatus(status));
    }

    private void publishSeatsChanged(Reservation reservation, SeatStatus newStatus) {
        List<Long> seatIds = reservation.getItems().stream()
                .map(item -> item.getEventSeat().getId())
                .toList();
        publisher.publishEvent(new SeatsChangedEvent(reservation.getEvent().getId(), seatIds, newStatus));
    }
}
