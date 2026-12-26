package com.university.ticketbooking.service;

import com.university.ticketbooking.exception.BusinessException;
import com.university.ticketbooking.exception.ResourceNotFoundException;
import com.university.ticketbooking.model.Room;
import com.university.ticketbooking.model.Seat;
import com.university.ticketbooking.repository.RoomRepository;
import com.university.ticketbooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;

    public RoomService(RoomRepository roomRepository, SeatRepository seatRepository) {
        this.roomRepository = roomRepository;
        this.seatRepository = seatRepository;
    }

    /** Cree une salle et genere ses sieges : rangees A, B, C... avec seatsPerRow places chacune. */
    @Transactional
    public Room createRoom(String name, int rows, int seatsPerRow) {
        if (rows < 1 || rows > 26) {
            throw new BusinessException("Le nombre de rangees doit etre entre 1 et 26");
        }
        if (seatsPerRow < 1 || seatsPerRow > 50) {
            throw new BusinessException("Le nombre de places par rangee doit etre entre 1 et 50");
        }
        if (roomRepository.existsByName(name)) {
            throw new BusinessException("Une salle porte deja ce nom : " + name);
        }

        Room room = new Room(name);
        for (int r = 0; r < rows; r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            for (int n = 1; n <= seatsPerRow; n++) {
                room.addSeat(new Seat(room, rowLabel, n));
            }
        }
        return roomRepository.save(room); // les sieges sont enregistres par cascade
    }

    @Transactional(readOnly = true)
    public Room getById(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salle introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Room> getAll() {
        return roomRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Seat> getSeats(Long roomId) {
        getById(roomId);
        return seatRepository.findByRoomIdOrderByRowLabelAscSeatNumberAsc(roomId);
    }
}
