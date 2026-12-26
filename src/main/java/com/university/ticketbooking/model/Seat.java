package com.university.ticketbooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "seat",
       uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "row_label", "seat_number"}))
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(name = "row_label", nullable = false, length = 5)
    private String rowLabel;

    @Column(name = "seat_number", nullable = false)
    private int seatNumber;

    protected Seat() {}

    public Seat(Room room, String rowLabel, int seatNumber) {
        this.room = room;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
    }

    /** Ex : "A5" */
    public String getLabel() { return rowLabel + seatNumber; }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public String getRowLabel() { return rowLabel; }
    public int getSeatNumber() { return seatNumber; }
}
