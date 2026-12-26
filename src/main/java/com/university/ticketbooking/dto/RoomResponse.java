package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.Room;

public record RoomResponse(Long id, String name) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getName());
    }
}
