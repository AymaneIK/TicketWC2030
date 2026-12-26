package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UserRequest(
        @NotBlank(message = "Le nom est obligatoire") String name,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email,
        UserRole role) {
}
