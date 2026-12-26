package com.university.ticketbooking.concurrency;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Pool fixe qui traite les demandes de reservation (4 threads par defaut).
 * Quand les 4 threads sont occupes, les demandes attendent dans la file interne du pool.
 */
@Component
// Detruit AVANT bookingService (donc avant la base) : les reservations en cours se terminent.
@DependsOn("bookingService")
public class BookingExecutor {

    private static final Logger log = LoggerFactory.getLogger(BookingExecutor.class);

    private final ThreadPoolExecutor pool;
    private final long shutdownTimeoutSeconds;

    public BookingExecutor(@Value("${booking.worker-count}") int workerCount,
                           @Value("${booking.shutdown-timeout-seconds:10}") long shutdownTimeoutSeconds) {
        // LinkedBlockingQueue = file INTERNE du pool : les taches y attendent quand tous les threads sont occupes.
        this.pool = new ThreadPoolExecutor(workerCount, workerCount, 0, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                Thread.ofPlatform().name("booking-worker-", 1).factory());
        this.shutdownTimeoutSeconds = shutdownTimeoutSeconds;
    }

    /** Confie une tache au pool. Le Future donne son resultat ou son exception. */
    public <T> Future<T> submit(Callable<T> task) {
        try {
            return pool.submit(task);
        } catch (RejectedExecutionException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Application en cours d'arret");
        }
    }

    /** Nombre de taches en attente d'un thread libre. */
    int queuedTasks() {
        return pool.getQueue().size();
    }

    /** shutdown, puis attente, puis shutdownNow en dernier recours. */
    @PreDestroy
    public void shutdown() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(shutdownTimeoutSeconds, TimeUnit.SECONDS)) {
                log.warn("Reservations non terminees apres {} s : interruption", shutdownTimeoutSeconds);
                cancelPendingTasks();
            }
        } catch (InterruptedException e) {
            cancelPendingTasks();
            Thread.currentThread().interrupt();
        }
    }

    /** Interrompt les threads et annule les taches jamais demarrees : personne n'attend indefiniment. */
    private void cancelPendingTasks() {
        pool.shutdownNow().forEach(pending -> ((Future<?>) pending).cancel(false));
    }
}
