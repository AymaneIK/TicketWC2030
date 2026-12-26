package com.university.ticketbooking.concurrency;

import com.university.ticketbooking.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Libere regulierement les places des reservations PENDING depassees. */
@Component
public class ReservationExpirationTask {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpirationTask.class);

    private final BookingService bookingService;

    public ReservationExpirationTask(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${booking.expiration-check-interval-seconds}", timeUnit = TimeUnit.SECONDS)
    public void expireOverdueReservations() {
        for (Long id : bookingService.getOverdueReservationIds()) {
            try {
                bookingService.expireReservation(id); // une transaction par reservation
            } catch (RuntimeException e) {
                log.warn("Expiration de la reservation {} impossible, nouvel essai plus tard", id, e);
            }
        }
    }
}
