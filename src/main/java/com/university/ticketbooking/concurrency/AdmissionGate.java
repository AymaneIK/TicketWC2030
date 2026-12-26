package com.university.ticketbooking.concurrency;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Admission dans la zone de reservation.
 * Le Semaphore equitable limite le nombre d'admis et fait attendre les threads HTTP en FIFO.
 * Toutes les transitions d'etat se font sous "synchronized" ; acquire() est toujours HORS du verrou.
 */
public class AdmissionGate implements AutoCloseable {

    public enum State { ACTIVE, WAITING, NONE }

    public record AdmissionStatus(State state, Instant expiresAt) {
    }

    /** Droit d'executer une operation : le permis n'est pas reattribue tant qu'il n'est pas rendu. */
    public interface Lease extends AutoCloseable {
        /** A appeler juste avant le commit : refuse (403) si l'admission est terminee. */
        void beginCommit();

        @Override
        void close();
    }

    /** Pas un record : chaque admission doit etre unique (comparaison par reference). */
    private static final class Admission {
        private Thread waiter;              // thread qui attend un permis
        private boolean active;             // permis obtenu
        private boolean revoked;            // expiree ou quittee
        private final Set<Operation> operations = new HashSet<>(); // reservations en cours
        private boolean automatic;          // remise en file par le systeme
        private boolean used;               // au moins une operation faite
        private boolean requeue;            // a remettre en file apres liberation du permis
        private long deadlineNanos;
        private Instant expiresAt;
        private ScheduledFuture<?> timer;
    }

    /** Une reservation en cours, executee par un thread donne. */
    private static final class Operation {
        private final Thread thread = Thread.currentThread();
        private boolean committing;
        private boolean interrupted;
        private boolean done;
    }

    private final Duration duration;
    private final int maxWaiting;
    private final Semaphore permits;
    private final ConcurrentMap<Long, Admission> admissions = new ConcurrentHashMap<>();
    private final ScheduledThreadPoolExecutor scheduler;
    private int waiting;
    private int httpWaiting;            // seuls les threads HTTP comptent pour maxWaiting
    private boolean closed;

    /** maxWaiting : nombre maximal de threads HTTP bloques, pour en laisser aux autres requetes. */
    public AdmissionGate(int capacity, Duration duration, int maxWaiting) {
        if (capacity < 1 || duration == null || duration.isZero() || duration.isNegative() || maxWaiting < 0) {
            throw new IllegalArgumentException("Configuration d'admission invalide");
        }
        this.duration = duration;
        this.maxWaiting = maxWaiting;
        this.permits = new Semaphore(capacity, true);
        this.scheduler = new ScheduledThreadPoolExecutor(1,
                Thread.ofPlatform().name("admission-timer").daemon().factory());
        this.scheduler.setRemoveOnCancelPolicy(true);
    }

    /**
     * Demande l'admission. Le thread appelant attend s'il n'y a plus de permis.
     * Si l'utilisateur est deja admis ou deja en attente, repond tout de suite sans second permis.
     *
     * @return NONE si l'attente a ete abandonnee par releaseAdmission()
     * @throws InterruptedException si le thread est interrompu pendant l'attente
     */
    public AdmissionStatus requestAdmission(Long userId) throws InterruptedException {
        Objects.requireNonNull(userId, "userId");
        Admission mine;
        synchronized (this) {
            checkOpen();
            revokeIfExpired(userId);
            Admission existing = admissions.get(userId);
            if (existing != null) {
                return statusOf(existing);
            }
            if (httpWaiting - permits.availablePermits() >= maxWaiting) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "File d'attente pleine, reessayez plus tard");
            }
            mine = register(userId, Thread.currentThread(), false);
            httpWaiting++;
        }

        try {
            return awaitPermit(userId, mine);
        } finally {
            synchronized (this) {
                httpWaiting--;
            }
        }
    }

    private Admission register(Long userId, Thread waiter, boolean automatic) {
        Admission admission = new Admission();
        admission.waiter = waiter;
        admission.automatic = automatic;
        admissions.put(userId, admission);
        waiting++;
        return admission;
    }

    private AdmissionStatus awaitPermit(Long userId, Admission mine) throws InterruptedException {
        try {
            permits.acquire();
        } catch (InterruptedException e) {
            synchronized (this) {
                waiting--;
                if (admissions.remove(userId, mine)) {
                    throw e; // interruption externe : aucun permis obtenu, donc rien a rendre
                }
                checkOpen();
                return new AdmissionStatus(State.NONE, null); // abandon volontaire
            }
        }

        synchronized (this) {
            waiting--;
            if (admissions.get(userId) != mine) { // abandon ou arret juste apres acquire()
                permits.release();
                Thread.interrupted();             // efface notre propre interruption
                checkOpen();
                return new AdmissionStatus(State.NONE, null);
            }
            activate(userId, mine);
            return statusOf(mine);
        }
    }

    /** Sortie volontaire, ou abandon de l'attente. Idempotent. */
    public synchronized boolean releaseAdmission(Long userId) {
        Admission admission = admissions.get(userId);
        if (admission == null) {
            return false;
        }
        if (!admission.active) {
            admissions.remove(userId, admission);
            admission.waiter.interrupt();
            return true;
        }
        return revoke(userId, admission);
    }

    public synchronized boolean hasActiveAdmission(Long userId) {
        revokeIfExpired(userId);
        Admission admission = admissions.get(userId);
        return admission != null && admission.active && !admission.revoked;
    }

    public synchronized AdmissionStatus getAdmissionStatus(Long userId) {
        revokeIfExpired(userId);
        Admission admission = admissions.get(userId);
        return admission == null ? new AdmissionStatus(State.NONE, null) : statusOf(admission);
    }

    /**
     * A appeler au debut d'une operation de reservation ; fermer le Lease apres le commit.
     * Si l'admission expire pendant l'operation, elle est revoquee tout de suite (nouvelles operations
     * refusees), l'operation commencee se termine, puis le permis est rendu.
     */
    public synchronized Lease enter(Long userId) {
        if (!hasActiveAdmission(userId)) {
            throw refusal(userId);
        }
        Admission admission = admissions.get(userId);
        Operation operation = new Operation();
        admission.operations.add(operation);
        admission.used = true;
        return new Lease() {
            @Override
            public void beginCommit() {
                synchronized (AdmissionGate.this) {
                    revokeIfExpired(userId);
                    if (admission.revoked) {
                        throw refusal(userId); // la transaction est annulee (rollback)
                    }
                    operation.committing = true; // a partir d'ici on n'interrompt plus
                }
            }

            @Override
            public void close() {
                synchronized (AdmissionGate.this) {
                    if (operation.done) {
                        return;
                    }
                    operation.done = true;
                    if (operation.interrupted && operation.thread == Thread.currentThread()) {
                        Thread.interrupted(); // le thread retourne propre dans son pool
                    }
                    admission.operations.remove(operation);
                    freeIfFinished(userId, admission);
                }
            }
        };
    }

    private ResponseStatusException refusal(Long userId) {
        Admission current = admissions.get(userId);
        boolean requeued = current != null && (current.requeue || !current.active);
        return new ResponseStatusException(HttpStatus.FORBIDDEN, requeued
                ? "Admission expiree : vous etes remis dans la file d'attente"
                : "Admission absente ou expiree");
    }

    public synchronized int activeCount() {
        return (int) admissions.values().stream().filter(a -> a.active).count();
    }

    public synchronized int waitingCount() {
        return waiting;
    }

    public int availablePermits() {
        return permits.availablePermits();
    }

    int pendingTimers() {
        return scheduler.getQueue().size();
    }

    /** Arret : reveille les threads en attente, annule les minuteurs, rend les permis. Idempotent. */
    @Override
    public void close() {
        synchronized (this) {
            if (closed) {
                return;
            }
            closed = true;
            int active = 0;
            for (Admission admission : admissions.values()) {
                if (admission.active) {
                    admission.timer.cancel(false);
                    active++;
                } else {
                    admission.waiter.interrupt();
                }
            }
            admissions.clear();
            permits.release(active);
            scheduler.shutdownNow();
        }
        try {
            scheduler.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ----- methodes privees : toujours appelees avec le verrou -----

    private void checkOpen() {
        if (closed) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Application en cours d'arret");
        }
    }

    /** Les 5 minutes commencent ici : a l'admission reelle. */
    private void activate(Long userId, Admission admission) {
        admission.waiter = null;
        admission.active = true;
        admission.deadlineNanos = System.nanoTime() + duration.toNanos();
        admission.expiresAt = Instant.now().plus(duration);
        admission.timer = scheduler.schedule(() -> expire(userId, admission),
                duration.toNanos(), TimeUnit.NANOSECONDS);
    }

    /**
     * Fin des 5 minutes : interrompt les reservations pas encore en commit et remet l'utilisateur en file.
     * Une admission obtenue automatiquement et jamais utilisee n'est pas remise en file
     * (sinon un utilisateur parti tournerait indefiniment).
     */
    private synchronized void expire(Long userId, Admission admission) {
        if (admissions.get(userId) != admission || admission.revoked) {
            return;
        }
        admission.requeue = !admission.automatic || admission.used;
        for (Operation operation : admission.operations) {
            if (!operation.committing) {
                operation.interrupted = true;
                operation.thread.interrupt();
            }
        }
        revoke(userId, admission);
    }

    private void revokeIfExpired(Long userId) {
        Admission admission = admissions.get(userId);
        if (admission != null && admission.active && System.nanoTime() - admission.deadlineNanos >= 0) {
            expire(userId, admission);
        }
    }

    /** Une seule revocation possible, et seulement pour CETTE admission. */
    private boolean revoke(Long userId, Admission admission) {
        if (admissions.get(userId) != admission || admission.revoked) {
            return false;
        }
        admission.revoked = true;
        admission.timer.cancel(false);
        freeIfFinished(userId, admission);
        return true;
    }

    /** Seul endroit (avec close) qui rend le permis d'une admission : remove ne reussit qu'une fois. */
    private void freeIfFinished(Long userId, Admission admission) {
        if (admission.revoked && admission.operations.isEmpty() && admissions.remove(userId, admission)) {
            permits.release(); // le premier de la file le recoit
            if (admission.requeue && !closed) {
                requeue(userId);
            }
        }
    }

    /** Aucune requete HTTP n'est ouverte : un thread virtuel attend le permis a la place de l'utilisateur. */
    private void requeue(Long userId) {
        Admission[] next = new Admission[1];
        Thread waiter = Thread.ofVirtual().unstarted(() -> {
            try {
                awaitPermit(userId, next[0]);
            } catch (InterruptedException | ResponseStatusException stopped) {
                // abandon ou arret de l'application
            }
        });
        next[0] = register(userId, waiter, true);
        waiter.start();
    }

    private AdmissionStatus statusOf(Admission admission) {
        if (!admission.active) {
            return new AdmissionStatus(State.WAITING, null);
        }
        return admission.revoked
                ? new AdmissionStatus(State.NONE, null)
                : new AdmissionStatus(State.ACTIVE, admission.expiresAt);
    }
}
