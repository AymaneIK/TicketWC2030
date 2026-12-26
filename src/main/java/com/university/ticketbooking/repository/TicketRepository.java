package com.university.ticketbooking.repository;

import com.university.ticketbooking.model.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCode(String code);

    /** Verrou : empeche deux scans simultanes du meme billet. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.code = :code")
    Optional<Ticket> findByCodeForUpdate(@Param("code") String code);

    @Query("select t from Ticket t where t.reservationItem.reservation.id = :reservationId")
    List<Ticket> findByReservationId(@Param("reservationId") Long reservationId);

    @Query("select t from Ticket t where t.reservationItem.reservation.user.id = :userId " +
           "order by t.issuedAt desc")
    List<Ticket> findByUserId(@Param("userId") Long userId);
}
