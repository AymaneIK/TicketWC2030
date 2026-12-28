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
    public String getLabel() {
        // Stade 3D : "B0322" = tribune basse, bloc 3, rang 22
        if (rowLabel.matches("[BH]\\d{4}")) {
            return "Tribune " + (rowLabel.charAt(0) == 'B' ? "Bas" : "Haut")
                    + ", bloc " + Integer.parseInt(rowLabel.substring(1, 3))
                    + ", rang " + Integer.parseInt(rowLabel.substring(3)) + ", place " + seatNumber;
        }
        return rowLabel + seatNumber;
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public String getRowLabel() { return rowLabel; }
    public int getSeatNumber() { return seatNumber; }
}
