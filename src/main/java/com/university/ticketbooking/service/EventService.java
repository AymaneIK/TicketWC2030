package com.university.ticketbooking.service;

import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.exception.ResourceNotFoundException;
import com.university.ticketbooking.model.*;
import com.university.ticketbooking.repository.EventRepository;
import com.university.ticketbooking.repository.EventSeatRepository;
import com.university.ticketbooking.repository.RoomRepository;
import com.university.ticketbooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;
    private final EventSeatRepository eventSeatRepository;

    public EventService(EventRepository eventRepository, RoomRepository roomRepository,
                        SeatRepository seatRepository, EventSeatRepository eventSeatRepository) {
        this.eventRepository = eventRepository;
        this.roomRepository = roomRepository;
        this.seatRepository = seatRepository;
        this.eventSeatRepository = eventSeatRepository;
    }

    /** Cree un evenement DRAFT avec un EventSeat AVAILABLE (au meme prix) pour chaque siege de la salle. */
    @Transactional
    public Event createEvent(String title, String description, LocalDateTime startDateTime,
                             Long roomId, BigDecimal price) {
        if (price == null || price.signum() < 0) {
            throw new BusinessException("Le prix doit etre positif ou nul");
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable : " + roomId));
        List<Seat> seats = seatRepository.findByRoomIdOrderByRowLabelAscSeatNumberAsc(roomId);
        if (seats.isEmpty()) {
            throw new BusinessException("La salle ne contient aucun siege");
        }

        Event event = new Event(title, description, startDateTime, room);
        for (Seat seat : seats) {
            event.addEventSeat(new EventSeat(event, seat, price));
        }
        return eventRepository.save(event); // les EventSeats sont enregistres par cascade
    }

    @Transactional
    public Event publishEvent(Long eventId) {
        Event event = getById(eventId);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new BusinessException("Seul un evenement DRAFT peut etre publie (statut actuel : "
                    + event.getStatus() + ")");
        }
        event.setStatus(EventStatus.PUBLISHED);
        return event;
    }

    /** Annule l'evenement : plus aucune nouvelle reservation possible. */
    @Transactional
    public Event cancelEvent(Long eventId) {
        Event event = getById(eventId);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Impossible d'annuler un evenement " + event.getStatus());
        }
        event.setStatus(EventStatus.CANCELLED);
        return event;
    }

    @Transactional(readOnly = true)
    public Event getById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evenement introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Event> getAll() {
        return eventRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Event> getByStatus(EventStatus status) {
        return eventRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<EventSeat> getEventSeats(Long eventId) {
        getById(eventId);
        return eventSeatRepository.findByEventId(eventId);
    }
}
