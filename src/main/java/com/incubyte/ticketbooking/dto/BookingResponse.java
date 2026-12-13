package com.incubyte.ticketbooking.dto;

import com.incubyte.ticketbooking.Enum.BookingStatus;
import com.incubyte.ticketbooking.entity.Booking;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
        Long bookingId,
        Long eventId,
        String eventName,
        String venue,
        Instant eventDate,
        Integer tickets,
        BigDecimal totalPrice,
        Instant bookingDate,
        BookingStatus status
) {
    public static BookingResponse from(Booking booking) {

        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getEvent().getName(),
                booking.getEvent().getVenue(),
                booking.getEvent().getDateTime(),
                booking.getTickets(),
                booking.getTotalPrice(),
                booking.getBookingDate(),
                booking.getStatus()
        );
    }
}
