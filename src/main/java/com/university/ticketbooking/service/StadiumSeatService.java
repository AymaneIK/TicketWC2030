package com.university.ticketbooking.service;

import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.model.*;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.EventSeatRepository;
import com.university.ticketbooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cree a la demande les places du stade 3D choisies par l'utilisateur ; le prix vient du serveur. */
@Service
public class StadiumSeatService {

    private static final Pattern LABEL =
            Pattern.compile("Tribune (Bas|Haut), bloc (\\d{1,2}), rang (\\d{1,2}), place (\\d{1,2})");

    private final EventRepository events;
    private final SeatRepository seats;
    private final EventSeatRepository eventSeats;
    private final TransactionTemplate transaction;

    public StadiumSeatService(EventRepository events, SeatRepository seats,
                              EventSeatRepository eventSeats, TransactionTemplate transaction) {
        this.events = events;
        this.seats = seats;
        this.eventSeats = eventSeats;
        this.transaction = transaction;
    }

    /** synchronized autour de la transaction : deux demandes ne creent pas le meme siege. */
    public synchronized List<Long> resolve(Long eventId, List<String> labels) {
        if (labels == null || labels.isEmpty() || labels.size() > 4) {
            throw new BusinessException("Choisissez entre 1 et 4 places");
        }
        return transaction.execute(status -> {
            Event event = events.findById(eventId)
                    .filter(e -> "tanger3d".equals(e.getLayout()))
                    .orElseThrow(() -> new BusinessException("Cet evenement n'a pas de stade 3D"));
            return labels.stream().distinct().map(label -> find(event, label).getId()).toList();
        });
    }

    private EventSeat find(Event event, String label) {
        Matcher m = LABEL.matcher(String.valueOf(label));
        if (!m.matches()) {
            throw new BusinessException("Place inconnue : " + label);
        }
        boolean low = m.group(1).equals("Bas");
        int block = Integer.parseInt(m.group(2));
        int row = Integer.parseInt(m.group(3));
        int number = Integer.parseInt(m.group(4));
        if (block < 1 || block > 32 || row < 1 || row > (low ? 22 : 18) || number < 1 || number > 60) {
            throw new BusinessException("Place inconnue : " + label);
        }
        String code = String.format("%s%02d%02d", low ? "B" : "H", block, row);
        Seat seat = seats.findByRoomIdAndRowLabelAndSeatNumber(event.getRoom().getId(), code, number)
                .orElseGet(() -> seats.save(new Seat(event.getRoom(), code, number)));
        BigDecimal price = event.getBasePrice().multiply(BigDecimal.valueOf(low ? 2 : 1));
        return eventSeats.findByEventIdAndSeatId(event.getId(), seat.getId())
                .orElseGet(() -> eventSeats.save(new EventSeat(event, seat, price)));
    }
}
