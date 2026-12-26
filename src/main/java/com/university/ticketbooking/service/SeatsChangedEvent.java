package com.university.ticketbooking.service;

import com.university.ticketbooking.model.SeatStatus;

import java.util.List;

/** Evenement interne publie quand des sieges changent de statut (utilise par le WebSocket a l'etape 7). */
public record SeatsChangedEvent(Long eventId, List<Long> eventSeatIds, SeatStatus newStatus) {
}
