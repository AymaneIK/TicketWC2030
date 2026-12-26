package com.university.ticketbooking.concurrency;

import java.util.function.BooleanSupplier;

/**
 * Boucle d'un worker. La même instance est exécutée par tous les threads : elle doit être thread-safe.
 * Quand stopRequested devient vrai, finir de vider la file puis retourner.
 */
@FunctionalInterface
public interface WorkerTask {
    void run(BooleanSupplier stopRequested);
}
