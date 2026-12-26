package com.university.ticketbooking.controller;

import com.university.ticketbooking.dto.TicketResponse;
import com.university.ticketbooking.dto.TicketVerificationResponse;
import com.university.ticketbooking.model.Ticket;
import com.university.ticketbooking.service.TicketService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/{code}")
    public TicketResponse get(@PathVariable String code) {
        return TicketResponse.from(ticketService.getByCode(code));
    }

    /** Verifie un billet sans le consommer. */
    @GetMapping("/{code}/verify")
    public TicketVerificationResponse verify(@PathVariable String code) {
        Ticket ticket = ticketService.getByCode(code);
        return new TicketVerificationResponse(ticket.getCode(), ticketService.verifyTicket(code), ticket.getStatus());
    }

    /** Valide le billet a l'entree : VALID -> USED (une seule fois). */
    @PostMapping("/{code}/use")
    public TicketResponse use(@PathVariable String code) {
        return TicketResponse.from(ticketService.markAsUsed(code));
    }

    @GetMapping("/user/{userId}")
    public List<TicketResponse> byUser(@PathVariable Long userId) {
        return ticketService.getByUser(userId).stream().map(TicketResponse::from).toList();
    }

    @GetMapping("/reservation/{reservationId}")
    public List<TicketResponse> byReservation(@PathVariable Long reservationId) {
        return ticketService.getByReservation(reservationId).stream().map(TicketResponse::from).toList();
    }
}
