package com.university.ticketbooking.service;

import com.university.ticketbooking.exception.ResourceNotFoundException;
import com.university.ticketbooking.model.EventSeat;
import com.university.ticketbooking.model.SeatStatus;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.EventSeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SeatService {

    private final EventRepository eventRepository;
    private final EventSeatRepository eventSeatRepository;

    public SeatService(EventRepository eventRepository, EventSeatRepository eventSeatRepository) {
        this.eventRepository = eventRepository;
        this.eventSeatRepository = eventSeatRepository;
    }

    @Transactional(readOnly = true)
    public List<EventSeat> getAvailableSeats(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Evenement introuvable : " + eventId);
        }
        return eventSeatRepository.findByEventIdAndStatus(eventId, SeatStatus.AVAILABLE);
    }
}
