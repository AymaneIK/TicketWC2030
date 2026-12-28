package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.Event;
import com.university.ticketbooking.model.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByStatus(EventStatus status);
    boolean existsByTitleAndStartDateTime(String title, java.time.LocalDateTime startDateTime);
}
