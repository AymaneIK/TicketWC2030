package com.university.ticketbooking.controller;

import com.university.ticketbooking.dto.StatisticsResponse;
import com.university.ticketbooking.service.StatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public StatisticsResponse global() {
        return new StatisticsResponse(
                statisticsService.countReservations(),
                statisticsService.totalRevenue(),
                statisticsService.reservationsByStatus(),
                statisticsService.mostPopularEvents(5));
    }

    @GetMapping("/events/{eventId}/available-seats")
    public Map<String, Long> availableSeats(@PathVariable Long eventId) {
        return Map.of("eventId", eventId, "availableSeats", statisticsService.countAvailableSeats(eventId));
    }
}
