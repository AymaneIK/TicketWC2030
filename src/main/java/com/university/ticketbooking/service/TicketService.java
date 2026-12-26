package com.university.ticketbooking.service;

import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.exception.ResourceNotFoundException;
import com.university.ticketbooking.model.*;
import com.university.ticketbooking.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    /** Genere un ticket par place. Appele par BookingService dans la transaction de confirmation. */
    @Transactional
    public List<Ticket> generateTickets(Reservation reservation) {
        List<Ticket> tickets = new ArrayList<>();
        for (ReservationItem item : reservation.getItems()) {
            Ticket ticket = new Ticket(item, generateCode());
            ticket.setQrCodeData(buildQrCodeData(ticket.getCode(), reservation, item));
            item.setTicket(ticket);
            tickets.add(ticketRepository.save(ticket));
        }
        return tickets;
    }

    /** Annule les tickets d'une reservation (refuse si un ticket a deja ete utilise). */
    @Transactional
    public void cancelTickets(Reservation reservation) {
        for (ReservationItem item : reservation.getItems()) {
            Ticket ticket = item.getTicket();
            if (ticket == null) continue;
            if (ticket.getStatus() == TicketStatus.USED) {
                throw new BusinessException("Annulation impossible : le billet " + ticket.getCode()
                        + " a deja ete utilise");
            }
            ticket.setStatus(TicketStatus.CANCELLED);
        }
    }

    @Transactional(readOnly = true)
    public Ticket getByCode(String code) {
        return ticketRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Billet introuvable : " + code));
    }

    @Transactional(readOnly = true)
    public List<Ticket> getByReservation(Long reservationId) {
        return ticketRepository.findByReservationId(reservationId);
    }

    @Transactional(readOnly = true)
    public List<Ticket> getByUser(Long userId) {
        return ticketRepository.findByUserId(userId);
    }

    /** Un billet est valide s'il est au statut VALID. */
    @Transactional(readOnly = true)
    public boolean verifyTicket(String code) {
        return getByCode(code).getStatus() == TicketStatus.VALID;
    }

    /** Marque un billet USED. Le verrou en base garantit qu'un seul scan simultane reussit. */
    @Transactional
    public Ticket markAsUsed(String code) {
        Ticket ticket = ticketRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new ResourceNotFoundException("Billet introuvable : " + code));
        if (ticket.getStatus() != TicketStatus.VALID) {
            throw new BusinessException("Billet non utilisable (statut : " + ticket.getStatus() + ")");
        }
        ticket.setStatus(TicketStatus.USED);
        ticket.setUsedAt(LocalDateTime.now());
        return ticket;
    }

    /** Contenu du QR code : code du billet + evenement + place. Ex : TICKET:TCK-AB12CD34EF56;EVENT:1;SEAT:A5 */
    private String buildQrCodeData(String code, Reservation reservation, ReservationItem item) {
        return "TICKET:" + code
                + ";EVENT:" + reservation.getEvent().getId()
                + ";SEAT:" + item.getEventSeat().getSeat().getLabel();
    }

    private String generateCode() {
        return "TCK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
