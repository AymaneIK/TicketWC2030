package com.university.ticketbooking.concurrency;

import com.university.ticketbooking.concurrency.AdmissionGate.State;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class AdmissionGateTest {

    private static final Duration LONG = Duration.ofMinutes(5);

    private AdmissionGate gate;
    private final ExecutorService clients = Executors.newCachedThreadPool(); // simule les threads HTTP

    @AfterEach
    void tearDown() {
        gate.close();
        clients.shutdownNow();
    }

    @Test
    void fiftyFirstThreadWaitsUntilAPermitIsReleased() throws Exception {
        gate = new AdmissionGate(50, LONG, 100);
        for (long id = 1; id <= 50; id++) {
            assertEquals(State.ACTIVE, gate.requestAdmission(id).state());
        }
        Future<State> next = clients.submit(() -> gate.requestAdmission(51L).state());
        await(() -> gate.waitingCount() == 1);
        assertFalse(next.isDone());

        gate.releaseAdmission(1L);
        assertEquals(State.ACTIVE, next.get(2, TimeUnit.SECONDS));
    }

    @Test
    void waitingThreadsAreServedInFifoOrder() throws Exception {
        gate = new AdmissionGate(1, LONG, 10);
        gate.requestAdmission(1L);
        Thread second = waiter(2L);
        Thread third = waiter(3L);

        gate.releaseAdmission(1L);
        second.join(2000);
        assertTrue(gate.hasActiveAdmission(2L));
        assertFalse(gate.hasActiveAdmission(3L));

        gate.releaseAdmission(2L);
        third.join(2000);
        assertTrue(gate.hasActiveAdmission(3L));
    }

    @Test
    void expirationRevokesAndAdmitsTheNextThread() throws Exception {
        gate = new AdmissionGate(1, Duration.ofMillis(300), 10);
        gate.requestAdmission(1L);
        Future<State> next = clients.submit(() -> gate.requestAdmission(2L).state());

        assertEquals(State.ACTIVE, next.get(3, TimeUnit.SECONDS));
        assertFalse(gate.hasActiveAdmission(1L));
        assertThrows(ResponseStatusException.class, () -> gate.enter(1L));
    }

    @Test
    void earlyReleaseCancelsTheTimerAndIsIdempotent() throws Exception {
        gate = new AdmissionGate(2, LONG, 10);
        gate.requestAdmission(1L);
        assertEquals(1, gate.pendingTimers());

        assertTrue(gate.releaseAdmission(1L));
        assertFalse(gate.releaseAdmission(1L));
        assertEquals(0, gate.pendingTimers());
        assertEquals(2, gate.availablePermits());
    }

    @Test
    void sameUserNeverGetsTwoPermits() throws Exception {
        gate = new AdmissionGate(5, LONG, 100);
        runTogether(30, i -> gate.requestAdmission(7L));

        assertEquals(1, gate.activeCount());
        assertEquals(4, gate.availablePermits());
    }

    @Test
    void interruptedWaiterTakesAndReleasesNothing() throws Exception {
        gate = new AdmissionGate(1, LONG, 10);
        gate.requestAdmission(1L);
        Thread second = waiter(2L);

        second.interrupt();
        second.join(2000);

        assertEquals(State.NONE, gate.getAdmissionStatus(2L).state());
        assertEquals(0, gate.availablePermits());
        gate.releaseAdmission(1L);
        assertEquals(1, gate.availablePermits());
    }

    @Test
    void waitingUserCanGiveUp() throws Exception {
        gate = new AdmissionGate(1, LONG, 10);
        gate.requestAdmission(1L);
        Future<State> second = clients.submit(() -> gate.requestAdmission(2L).state());
        await(() -> gate.getAdmissionStatus(2L).state() == State.WAITING);

        assertTrue(gate.releaseAdmission(2L));
        assertEquals(State.NONE, second.get(2, TimeUnit.SECONDS));
        assertEquals(0, gate.availablePermits());
    }

    @Test
    void permitIsKeptWhileAnOperationIsRunning() throws Exception {
        gate = new AdmissionGate(1, LONG, 10);
        gate.requestAdmission(1L);
        AdmissionGate.Lease lease = gate.enter(1L);

        gate.releaseAdmission(1L);
        assertFalse(gate.hasActiveAdmission(1L));
        assertEquals(0, gate.availablePermits());

        lease.close();
        lease.close();
        assertEquals(1, gate.availablePermits());
    }

    @Test
    void expirationRacingWithReleaseNeverReleasesTwice() throws Exception {
        for (int round = 0; round < 30; round++) {
            gate = new AdmissionGate(20, Duration.ofMillis(10), 10);
            for (long id = 1; id <= 20; id++) {
                gate.requestAdmission(id);
            }
            Thread.sleep(9);
            runTogether(20, i -> gate.releaseAdmission((long) i));

            await(() -> gate.activeCount() == 0 && gate.waitingCount() == 0);
            assertEquals(20, gate.availablePermits());
            gate.close();
        }
    }

    @Test
    void expiryInterruptsTheRunningOperationAndForbidsItsCommit() throws Exception {
        gate = new AdmissionGate(1, Duration.ofMillis(200), 10);
        gate.requestAdmission(1L);
        Future<Boolean> booking = clients.submit(() -> {
            try (AdmissionGate.Lease lease = gate.enter(1L)) {
                try {
                    Thread.sleep(5000);
                    return false;
                } catch (InterruptedException expected) {
                    assertThrows(ResponseStatusException.class, lease::beginCommit);
                    return true;
                }
            }
        });

        assertTrue(booking.get(3, TimeUnit.SECONDS));
    }

    @Test
    void expiredUserGoesToTheEndOfTheQueue() throws Exception {
        gate = new AdmissionGate(1, Duration.ofMillis(300), 10);
        gate.requestAdmission(1L);
        waiter(2L);

        await(() -> gate.hasActiveAdmission(2L));
        assertEquals(State.WAITING, gate.getAdmissionStatus(1L).state());

        await(() -> gate.hasActiveAdmission(1L)); // son tour revient apres l'utilisateur 2
    }

    @Test
    void absentUserIsNotRequeuedForever() throws Exception {
        gate = new AdmissionGate(1, Duration.ofMillis(100), 10);
        gate.requestAdmission(1L);

        Thread.sleep(600);

        assertEquals(State.NONE, gate.getAdmissionStatus(1L).state());
        assertEquals(1, gate.availablePermits());
    }

    @Test
    void tooManyWaitersAreRefused() throws Exception {
        gate = new AdmissionGate(1, LONG, 1);
        gate.requestAdmission(1L);
        waiter(2L);

        assertThrows(ResponseStatusException.class, () -> gate.requestAdmission(3L));
    }

    @Test
    void closingWakesWaitingThreadsAndReturnsPermits() throws Exception {
        gate = new AdmissionGate(1, LONG, 10);
        gate.requestAdmission(1L);
        Thread second = waiter(2L);

        gate.close();
        second.join(2000);

        assertFalse(second.isAlive());
        assertEquals(1, gate.availablePermits());
    }

    @Test
    void loadWith200ClientsNeverExceeds50Admitted() throws Exception {
        gate = new AdmissionGate(50, LONG, 200);
        AtomicInteger inside = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();

        runTogether(200, i -> {
            assertEquals(State.ACTIVE, gate.requestAdmission((long) i).state());
            highest.accumulateAndGet(inside.incrementAndGet(), Math::max);
            Thread.sleep(5);
            inside.decrementAndGet();
            gate.releaseAdmission((long) i);
        });

        assertTrue(highest.get() <= 50);
        assertEquals(50, gate.availablePermits());
    }

    // ----- outils -----

    private interface Client {
        void run(int number) throws Exception;
    }

    private void runTogether(int count, Client client) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            int number = i;
            futures.add(clients.submit(() -> {
                start.await();
                client.run(number);
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) {
            future.get(20, TimeUnit.SECONDS);
        }
    }

    /** Lance un client et attend qu'il soit vraiment bloque dans acquire(). */
    private Thread waiter(long userId) throws InterruptedException {
        Thread thread = new Thread(() -> {
            try {
                gate.requestAdmission(userId);
            } catch (InterruptedException | ResponseStatusException expected) {
                // interruption ou arret voulu par le test
            }
        });
        thread.start();
        await(() -> thread.getState() == Thread.State.WAITING);
        return thread;
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (!condition.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < deadline, "condition jamais atteinte");
            Thread.sleep(5);
        }
    }
}
