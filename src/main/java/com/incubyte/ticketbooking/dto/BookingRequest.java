package com.incubyte.ticketbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull(message = "Ticket count is required")
        @Min(value = 1, message = "At least one ticket is required")
        Integer tickets
) {
}
