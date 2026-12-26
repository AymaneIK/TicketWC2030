package com.university.ticketbooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "event")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime startDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventStatus status = EventStatus.DRAFT;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL)
    private List<EventSeat> eventSeats = new ArrayList<>();

    protected Event() {}

    public Event(String title, String description, LocalDateTime startDateTime, Room room) {
        this.title = title;
        this.description = description;
        this.startDateTime = startDateTime;
        this.room = room;
    }

    public void addEventSeat(EventSeat eventSeat) { eventSeats.add(eventSeat); }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getStartDateTime() { return startDateTime; }
    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }
    public Room getRoom() { return room; }
    public List<EventSeat> getEventSeats() { return eventSeats; }
}
