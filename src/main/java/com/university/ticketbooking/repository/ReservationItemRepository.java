package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.ReservationItem;
import com.university.ticketbooking.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface ReservationItemRepository extends JpaRepository<ReservationItem, Long> {

    /** Nombre de places d'un utilisateur pour un evenement, selon le statut des reservations. */
    @Query("select count(i) from ReservationItem i where i.reservation.user.id = :userId " +
           "and i.reservation.event.id = :eventId and i.reservation.status in :statuses")
    long countSeats(@Param("userId") Long userId,
                    @Param("eventId") Long eventId,
                    @Param("statuses") Collection<ReservationStatus> statuses);
}
