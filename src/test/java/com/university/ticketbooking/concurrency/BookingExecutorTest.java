package com.university.ticketbooking.concurrency;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class BookingExecutorTest {

    @Test
    void neverMoreThanFourTasksAtTheSameTime() throws Exception {
        BookingExecutor executor = new BookingExecutor(4, 5);
        AtomicInteger running = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            results.add(executor.submit(() -> {
                highest.accumulateAndGet(running.incrementAndGet(), Math::max);
                Thread.sleep(20);
                running.decrementAndGet();
                return Thread.currentThread().getName();
            }));
        }
        for (Future<String> result : results) {
            assertTrue(result.get().startsWith("booking-worker-"));
        }
        assertEquals(4, highest.get());
        executor.shutdown();
    }

    @Test
    void extraTasksWaitInTheInternalQueue() throws Exception {
        BookingExecutor executor = new BookingExecutor(2, 5);
        CountDownLatch release = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            results.add(executor.submit(() -> release.await(5, TimeUnit.SECONDS)));
        }
        assertEquals(3, executor.queuedTasks());

        release.countDown();
        for (Future<Boolean> result : results) {
            assertTrue(result.get(5, TimeUnit.SECONDS));
        }
        executor.shutdown();
    }

    @Test
    void forcedShutdownInterruptsRunningTasksAndCancelsQueuedOnes() throws Exception {
        BookingExecutor executor = new BookingExecutor(1, 0);
        CountDownLatch started = new CountDownLatch(1);
        Future<Object> running = executor.submit(() -> {
            started.countDown();
            Thread.sleep(10_000);
            return null;
        });
        Future<Object> queued = executor.submit(() -> "jamais");
        assertTrue(started.await(2, TimeUnit.SECONDS));

        executor.shutdown();

        assertThrows(ExecutionException.class, () -> running.get(2, TimeUnit.SECONDS));
        assertTrue(queued.isCancelled());
    }

    @Test
    void errorsReachTheCallerAndShutdownRefusesNewTasks() {
        BookingExecutor executor = new BookingExecutor(1, 5);
        Future<Object> failing = executor.submit(() -> {
            throw new IllegalStateException("x");
        });
        ExecutionException error = assertThrows(ExecutionException.class, failing::get);
        assertInstanceOf(IllegalStateException.class, error.getCause());

        executor.shutdown();
        assertThrows(ResponseStatusException.class, () -> executor.submit(() -> "trop tard"));
    }
}
