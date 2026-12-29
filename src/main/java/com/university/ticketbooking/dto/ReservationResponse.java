package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.Reservation;
import com.university.ticketbooking.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationResponse(Long id, Long userId, Long eventId, String eventTitle,
                                  ReservationStatus status, LocalDateTime createdAt,
                                  LocalDateTime expiresAt, BigDecimal totalAmount,
                                  boolean forResale, List<ReservationItemResponse> items) {

    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(
                r.getId(),
                r.getUser().getId(),
                r.getEvent().getId(),
                r.getEvent().getTitle(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getExpiresAt(),
                r.getTotalAmount(),
                r.isForResale(),
                r.getItems().stream().map(ReservationItemResponse::from).toList());
    }
}
