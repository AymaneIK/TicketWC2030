package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.User;
import com.university.ticketbooking.model.UserRole;

public record UserResponse(Long id, String name, String email, UserRole role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
