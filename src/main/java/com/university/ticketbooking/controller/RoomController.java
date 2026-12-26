package com.university.ticketbooking.controller;

import com.university.ticketbooking.dto.RoomRequest;
import com.university.ticketbooking.dto.RoomResponse;
import com.university.ticketbooking.dto.SeatResponse;
import com.university.ticketbooking.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return RoomResponse.from(roomService.createRoom(request.name(), request.rows(), request.seatsPerRow()));
    }

    @GetMapping
    public List<RoomResponse> list() {
        return roomService.getAll().stream().map(RoomResponse::from).toList();
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable Long id) {
        return RoomResponse.from(roomService.getById(id));
    }

    @GetMapping("/{id}/seats")
    public List<SeatResponse> seats(@PathVariable Long id) {
        return roomService.getSeats(id).stream().map(SeatResponse::from).toList();
    }
}
