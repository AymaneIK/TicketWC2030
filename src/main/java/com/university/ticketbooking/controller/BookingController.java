package com.university.ticketbooking.controller;

import com.university.ticketbooking.concurrency.AdmissionGate;
import com.university.ticketbooking.concurrency.AdmissionGate.AdmissionStatus;
import com.university.ticketbooking.concurrency.BookingExecutor;
import com.university.ticketbooking.dto.ReservationRequest;
import com.university.ticketbooking.dto.ReservationResponse;
import com.university.ticketbooking.model.Reservation;
import com.university.ticketbooking.service.BookingService;
import com.university.ticketbooking.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private static final Logger log = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;
    private final UserService userService;
    private final AdmissionGate admissionGate;

    private final BookingExecutor bookingExecutor;

    public BookingController(BookingService bookingService, UserService userService,
                             AdmissionGate admissionGate, BookingExecutor bookingExecutor) {
        this.bookingExecutor = bookingExecutor;
        this.bookingService = bookingService;
        this.userService = userService;
        this.admissionGate = admissionGate;
    }

    /** Le thread HTTP attend ici tant que les 50 permis sont pris, puis la requete se termine. */
    @PostMapping("/admission/{userId}")
    public AdmissionStatus requestAdmission(@PathVariable Long userId) {
        userService.getById(userId); // 404 si l'utilisateur n'existe pas
        try {
            return admissionGate.requestAdmission(userId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Attente interrompue");
        }
    }

    @GetMapping("/admission/{userId}")
    public AdmissionStatus admissionStatus(@PathVariable Long userId) {
        return admissionGate.getAdmissionStatus(userId);
    }

    @DeleteMapping("/admission/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long userId) {
        admissionGate.releaseAdmission(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@Valid @RequestBody ReservationRequest request) {
        if (request.eventSeatIds().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant de place invalide");
        }
        // La reservation est executee par un des threads du pool ; le thread HTTP attend le resultat.
        Future<Reservation> task = bookingExecutor.submit(() -> {
            log.info("Utilisateur {} traite par {}", request.userId(), Thread.currentThread().getName());
            return bookingService.createReservation(request.userId(), request.eventId(), request.eventSeatIds());
        });
        return ReservationResponse.from(resultOf(task));
    }

    /** Attend le Future et relance l'exception d'origine (409, 404, 403...). */
    private static Reservation resultOf(Future<Reservation> task) {
        try {
            return task.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new IllegalStateException(e.getCause());
        } catch (CancellationException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Demande annulee");
        } catch (InterruptedException e) {
            task.cancel(false); // si la tache attend encore, elle ne demarrera pas
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Attente interrompue");
        }
    }

    @PostMapping("/{id}/confirm")
    public ReservationResponse confirm(@PathVariable Long id, @RequestParam(required = false) String promo) {
        return ReservationResponse.from(bookingService.confirmReservation(id, promo));
    }

    @PostMapping("/{id}/cancel")
    public ReservationResponse cancel(@PathVariable Long id) {
        return ReservationResponse.from(bookingService.cancelReservation(id));
    }

    @PostMapping("/{id}/resale")
    public ReservationResponse toggleResale(@PathVariable Long id) {
        return ReservationResponse.from(bookingService.toggleResale(id));
    }

    @GetMapping("/resale")
    public List<ReservationResponse> resaleListings() {
        return bookingService.getResaleListings().stream().map(ReservationResponse::from).toList();
    }

    @PostMapping("/{id}/resale/buy")
    public ReservationResponse buyResale(@PathVariable Long id, @RequestParam Long buyerId) {
        return ReservationResponse.from(bookingService.buyResale(id, buyerId));
    }

    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable Long id) {
        return ReservationResponse.from(bookingService.getReservation(id));
    }

    @GetMapping("/user/{userId}")
    public List<ReservationResponse> byUser(@PathVariable Long userId) {
        return bookingService.getUserReservations(userId).stream().map(ReservationResponse::from).toList();
    }
}
