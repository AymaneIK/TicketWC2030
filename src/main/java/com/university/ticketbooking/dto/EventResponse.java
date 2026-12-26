package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.Event;
import com.university.ticketbooking.model.EventStatus;

import java.time.LocalDateTime;

public record EventResponse(Long id, String title, String description, LocalDateTime startDateTime,
                            EventStatus status, Long roomId, String roomName) {

    public static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getTitle(), event.getDescription(),
                event.getStartDateTime(), event.getStatus(),
                event.getRoom().getId(), event.getRoom().getName());
    }
}
