package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.TicketStatus;

public record TicketVerificationResponse(String code, boolean valid, TicketStatus status) {
}
