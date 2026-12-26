package com.university.ticketbooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "event_seat",
       uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "seat_id"}))
public class EventSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToOne(optional = false)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    protected EventSeat() {}

    public EventSeat(Event event, Seat seat, BigDecimal price) {
        this.event = event;
        this.seat = seat;
        this.price = price;
    }

    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public Seat getSeat() { return seat; }
    public SeatStatus getStatus() { return status; }
    public void setStatus(SeatStatus status) { this.status = status; }
    public BigDecimal getPrice() { return price; }
}
