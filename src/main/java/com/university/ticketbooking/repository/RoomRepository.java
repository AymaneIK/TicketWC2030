package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByName(String name);
    java.util.Optional<Room> findByName(String name);
}
