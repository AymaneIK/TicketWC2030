package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.EventSeat;
import com.university.ticketbooking.model.SeatStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {

    @Query("select es from EventSeat es where es.event.id = :eventId " +
           "order by es.seat.rowLabel, es.seat.seatNumber")
    List<EventSeat> findByEventId(@Param("eventId") Long eventId);

    @Query("select es from EventSeat es where es.event.id = :eventId and es.status = :status " +
           "order by es.seat.rowLabel, es.seat.seatNumber")
    List<EventSeat> findByEventIdAndStatus(@Param("eventId") Long eventId,
                                           @Param("status") SeatStatus status);

    long countByEventIdAndStatus(Long eventId, SeatStatus status);

    /**
     * SELECT ... FOR UPDATE : verrouille les lignes en base jusqu'a la fin de la transaction.
     * Tri par id : tous les threads verrouillent dans le meme ordre (pas de deadlock).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select es from EventSeat es where es.id in :ids order by es.id")
    List<EventSeat> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    java.util.Optional<EventSeat> findByEventIdAndSeatId(Long eventId, Long seatId);
}
