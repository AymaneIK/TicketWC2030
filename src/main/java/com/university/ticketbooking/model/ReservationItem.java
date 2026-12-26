package com.university.ticketbooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "reservation_item")
public class ReservationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_seat_id")
    private EventSeat eventSeat;

    /** Prix copie depuis EventSeat au moment de la reservation. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @OneToOne(mappedBy = "reservationItem", cascade = CascadeType.ALL)
    private Ticket ticket;

    protected ReservationItem() {}

    public ReservationItem(Reservation reservation, EventSeat eventSeat, BigDecimal price) {
        this.reservation = reservation;
        this.eventSeat = eventSeat;
        this.price = price;
    }

    public Long getId() { return id; }
    public Reservation getReservation() { return reservation; }
    public EventSeat getEventSeat() { return eventSeat; }
    public BigDecimal getPrice() { return price; }
    public Ticket getTicket() { return ticket; }
    public void setTicket(Ticket ticket) { this.ticket = ticket; }
}
