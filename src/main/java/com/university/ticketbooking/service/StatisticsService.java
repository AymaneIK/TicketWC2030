package com.university.ticketbooking.service;

import com.university.ticketbooking.model.Event;
import com.university.ticketbooking.model.Reservation;
import com.university.ticketbooking.model.ReservationStatus;
import com.university.ticketbooking.model.SeatStatus;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.EventSeatRepository;
import com.university.ticketbooking.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StatisticsService {

    /** Resultat simple pour le classement des evenements. */
    public record PopularEvent(Long eventId, String title, long seatsSold) {}

    private final ReservationRepository reservationRepository;
    private final EventSeatRepository eventSeatRepository;
    private final EventRepository eventRepository;

    public StatisticsService(ReservationRepository reservationRepository,
                             EventSeatRepository eventSeatRepository,
                             EventRepository eventRepository) {
        this.reservationRepository = reservationRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.eventRepository = eventRepository;
    }

    public long countReservations() {
        return reservationRepository.count();
    }

    public long countAvailableSeats(Long eventId) {
        return eventSeatRepository.countByEventIdAndStatus(eventId, SeatStatus.AVAILABLE);
    }

    /** Revenus = somme des reservations CONFIRMED. */
    public BigDecimal totalRevenue() {
        return reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .map(Reservation::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Nombre de reservations par statut (les statuts sans reservation apparaissent avec 0). */
    public Map<ReservationStatus, Long> reservationsByStatus() {
        Map<ReservationStatus, Long> result = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus status : ReservationStatus.values()) {
            result.put(status, 0L);
        }
        reservationRepository.findAll().stream()
                .collect(Collectors.groupingBy(Reservation::getStatus, Collectors.counting()))
                .forEach(result::put);
        return result;
    }

    /** Evenements classes par nombre de places vendues (reservations CONFIRMED). */
    public List<PopularEvent> mostPopularEvents(int limit) {
        Map<Long, Long> soldByEvent = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .collect(Collectors.groupingBy(
                        r -> r.getEvent().getId(),
                        Collectors.summingLong(r -> r.getItems().size())));

        Map<Long, String> titles = eventRepository.findAll().stream()
                .collect(Collectors.toMap(Event::getId, Event::getTitle));

        return soldByEvent.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new PopularEvent(e.getKey(), titles.get(e.getKey()), e.getValue()))
                .toList();
    }
}
