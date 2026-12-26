package com.university.ticketbooking.controller;

import com.university.ticketbooking.dto.EventSeatResponse;
import com.university.ticketbooking.service.EventService;
import com.university.ticketbooking.service.SeatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/seats")
public class SeatController {

    private final EventService eventService;
    private final SeatService seatService;

    public SeatController(EventService eventService, SeatService seatService) {
        this.eventService = eventService;
        this.seatService = seatService;
    }

    /** Plan de salle complet : toutes les places avec leur statut (AVAILABLE / HELD / SOLD). */
    @GetMapping
    public List<EventSeatResponse> seatMap(@PathVariable Long eventId) {
        return eventService.getEventSeats(eventId).stream().map(EventSeatResponse::from).toList();
    }

    /** Uniquement les places disponibles. */
    @GetMapping("/available")
    public List<EventSeatResponse> available(@PathVariable Long eventId) {
        return seatService.getAvailableSeats(eventId).stream().map(EventSeatResponse::from).toList();
    }
}
