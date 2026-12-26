package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.Ticket;
import com.university.ticketbooking.model.TicketStatus;

import java.time.LocalDateTime;

public record TicketResponse(String code, String qrCodeData, TicketStatus status, LocalDateTime issuedAt, LocalDateTime usedAt,
                             Long reservationId, Long eventId, String eventTitle, String seatLabel) {

    public static TicketResponse from(Ticket t) {
        var item = t.getReservationItem();
        var reservation = item.getReservation();
        return new TicketResponse(
                t.getCode(), t.getQrCodeData(), t.getStatus(), t.getIssuedAt(), t.getUsedAt(),
                reservation.getId(),
                reservation.getEvent().getId(),
                reservation.getEvent().getTitle(),
                item.getEventSeat().getSeat().getLabel());
    }
}
