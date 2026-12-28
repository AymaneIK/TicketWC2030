package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByRoomIdOrderByRowLabelAscSeatNumberAsc(Long roomId);
    java.util.Optional<Seat> findByRoomIdAndRowLabelAndSeatNumber(Long roomId, String rowLabel, int seatNumber);
}
