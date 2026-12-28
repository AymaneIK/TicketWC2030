package com.university.ticketbooking.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.ticketbooking.model.*;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.RoomRepository;
import com.university.ticketbooking.repository.SeatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Cree les salles, les sieges et les evenements de catalog.json s'ils n'existent pas encore. */
@Component
@ConditionalOnProperty(name = "booking.seed-catalog", havingValue = "true")
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final int SEATS_PER_ROW = 50;

    private final EventRepository events;
    private final RoomRepository rooms;
    private final SeatRepository seats;
    private final TransactionTemplate transaction;
    private final ObjectMapper json;

    public CatalogSeeder(EventRepository events, RoomRepository rooms, SeatRepository seats,
                         TransactionTemplate transaction, ObjectMapper json) {
        this.events = events;
        this.rooms = rooms;
        this.seats = seats;
        this.transaction = transaction;
        this.json = json;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        JsonNode layouts = read("layouts.json");
        for (JsonNode item : read("catalog.json")) {
            transaction.executeWithoutResult(status -> create(item, layouts));
        }
        log.info("Catalogue pret : {} evenements", events.count());
    }

    private JsonNode read(String file) throws IOException {
        try (InputStream in = new ClassPathResource(file).getInputStream()) {
            return json.readTree(in);
        }
    }

    private void create(JsonNode item, JsonNode layouts) {
        String title = item.get("title").asText();
        LocalDateTime start = LocalDateTime.parse(item.get("date").asText());
        if (events.existsByTitleAndStartDateTime(title, start)) {
            return;
        }
        String category = item.get("category").asText();
        String venue = item.get("venue").asText();
        String layout = title.equals("Maroc vs France") ? "tanger3d"
                : category.equals("concert") ? "grid" : category.equals("basket") ? "court" : "stadium";
        BigDecimal price = item.get("price").decimalValue();

        Room room = rooms.findByName(venue).orElseGet(() -> rooms.save(new Room(venue)));
        Event event = new Event(title, null, start, room);
        List<String> teams = new ArrayList<>();
        item.path("teams").forEach(t -> teams.add(t.get("name").asText() + ":" + t.get("flag").asText()));
        List<String> wiki = new ArrayList<>();
        item.path("wiki").forEach(w -> wiki.add(w.asText()));
        event.describe(category, item.get("city").asText(), layout,
                teams.isEmpty() ? null : String.join(",", teams),
                wiki.isEmpty() ? null : String.join("|", wiki), price);
        event.setStatus(EventStatus.PUBLISHED);

        // Le stade 3D a des milliers de sieges : ils sont crees a la premiere reservation.
        if (!layout.equals("tanger3d")) {
            JsonNode factors = layouts.get(layout);
            List<Seat> roomSeats = seatsFor(room, factors.size());
            for (int i = 0; i < factors.size(); i++) {
                event.addEventSeat(new EventSeat(event, roomSeats.get(i), price.multiply(factors.get(i).decimalValue())));
            }
        }
        events.save(event);
    }

    /** Sieges A1..A50, B1.. de la salle, completes si besoin. */
    private List<Seat> seatsFor(Room room, int count) {
        List<Seat> existing = seats.findByRoomIdOrderByRowLabelAscSeatNumberAsc(room.getId()).stream()
                .filter(s -> s.getRowLabel().length() == 1)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        for (int i = existing.size(); i < count; i++) {
            String row = String.valueOf((char) ('A' + i / SEATS_PER_ROW));
            existing.add(seats.save(new Seat(room, row, i % SEATS_PER_ROW + 1)));
        }
        return existing;
    }
}
