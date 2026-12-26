package com.university.ticketbooking.controller;

import com.university.ticketbooking.dto.EventRequest;
import com.university.ticketbooking.dto.EventResponse;
import com.university.ticketbooking.model.Event;
import com.university.ticketbooking.model.EventStatus;
import com.university.ticketbooking.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        Event event = eventService.createEvent(request.title(), request.description(),
                request.startDateTime(), request.roomId(), request.price());
        return EventResponse.from(event);
    }

    /** GET /api/events  ou  GET /api/events?status=PUBLISHED */
    @GetMapping
    public List<EventResponse> list(@RequestParam(required = false) EventStatus status) {
        List<Event> events = (status == null) ? eventService.getAll() : eventService.getByStatus(status);
        return events.stream().map(EventResponse::from).toList();
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return EventResponse.from(eventService.getById(id));
    }

    @PostMapping("/{id}/publish")
    public EventResponse publish(@PathVariable Long id) {
        return EventResponse.from(eventService.publishEvent(id));
    }

    @PostMapping("/{id}/cancel")
    public EventResponse cancel(@PathVariable Long id) {
        return EventResponse.from(eventService.cancelEvent(id));
    }
}
