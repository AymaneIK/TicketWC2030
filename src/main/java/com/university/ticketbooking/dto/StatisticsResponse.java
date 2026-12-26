package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.ReservationStatus;
import com.university.ticketbooking.service.StatisticsService.PopularEvent;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record StatisticsResponse(long totalReservations, BigDecimal totalRevenue,
                                 Map<ReservationStatus, Long> reservationsByStatus,
                                 List<PopularEvent> popularEvents) {
}
