package com.university.ticketbooking.service;

import com.university.ticketbooking.concurrency.AdmissionGate;
import com.university.ticketbooking.concurrency.BookingExecutor;
import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.model.Event;
import com.university.ticketbooking.model.Room;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Vrais services, vraies transactions, vraie base (H2 ici, MariaDB avec SeatConcurrencyMariaDbTest). */
@SpringBootTest
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:seats;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class SeatConcurrencyTest {

    @Autowired UserService userService;
    @Autowired RoomService roomService;
    @Autowired EventService eventService;
    @Autowired BookingService bookingService;
    @Autowired AdmissionGate gate;
    @Autowired BookingExecutor executor;

    private Long newUser() {
        return userService.createUser("Test", UUID.randomUUID() + "@test.com", null).getId();
    }

    private Event newPublishedEvent() {
        Room room = roomService.createRoom("Salle " + UUID.randomUUID(), 1, 5);
        Event event = eventService.createEvent("Test", null, LocalDateTime.now().plusDays(1),
                room.getId(), BigDecimal.TEN);
        return eventService.publishEvent(event.getId());
    }

    @Test
    void onlyOneOfTwentyClientsGetsTheSameSeat() throws Exception {
        Long eventId = newPublishedEvent().getId();
        Long seatId = eventService.getEventSeats(eventId).get(0).getId();
        List<Long> users = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Long userId = newUser();
            gate.requestAdmission(userId);
            users.add(userId);
        }

        ExecutorService clients = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (Long userId : users) {
            results.add(clients.submit(() -> {
                start.await();
                try {
                    bookingService.createReservation(userId, eventId, List.of(seatId));
                    return true;
                } catch (BusinessException refused) {
                    return false;
                }
            }));
        }
        start.countDown();

        int successes = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        clients.shutdown();
        users.forEach(gate::releaseAdmission);

        assertEquals(1, successes);
    }

    @Test
    void twoWorkersCompetingForTheSameSeatOnlyOneWins() throws Exception {
        Long eventId = newPublishedEvent().getId();
        Long seatId = eventService.getEventSeats(eventId).get(0).getId();
        CountDownLatch bothRunning = new CountDownLatch(2);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Long userId = newUser();
            gate.requestAdmission(userId);
            results.add(executor.submit(() -> {
                bothRunning.countDown();
                assertTrue(bothRunning.await(5, TimeUnit.SECONDS)); // deux threads en meme temps
                try {
                    bookingService.createReservation(userId, eventId, List.of(seatId));
                    return "OK " + Thread.currentThread().getName();
                } catch (BusinessException refused) {
                    return "REFUS " + Thread.currentThread().getName();
                } finally {
                    gate.releaseAdmission(userId);
                }
            }));
        }
        List<String> outcomes = new ArrayList<>();
        for (Future<String> result : results) {
            outcomes.add(result.get(30, TimeUnit.SECONDS));
        }

        assertEquals(1, outcomes.stream().filter(o -> o.startsWith("OK")).count(), outcomes.toString());
        assertEquals(2, outcomes.stream().map(o -> o.split(" ")[1]).distinct().count());
    }

    @Test
    void bookingIsRefusedWithoutActiveAdmission() throws Exception {
        Long eventId = newPublishedEvent().getId();
        Long seatId = eventService.getEventSeats(eventId).get(0).getId();
        Long userId = newUser();
        gate.requestAdmission(userId);
        gate.releaseAdmission(userId); // meme effet que l'expiration

        assertThrows(ResponseStatusException.class,
                () -> bookingService.createReservation(userId, eventId, List.of(seatId)));
    }

    @Test
    void permitIsReturnedAfterTheTransaction() throws Exception {
        Long eventId = newPublishedEvent().getId();
        Long seatId = eventService.getEventSeats(eventId).get(0).getId();
        Long userId = newUser();
        int before = gate.availablePermits();
        gate.requestAdmission(userId);

        bookingService.createReservation(userId, eventId, List.of(seatId));
        gate.releaseAdmission(userId);

        assertEquals(before, gate.availablePermits());
    }
}
