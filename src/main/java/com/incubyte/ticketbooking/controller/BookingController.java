package com.incubyte.ticketbooking.controller;


import com.incubyte.ticketbooking.dto.BookingRequest;
import com.incubyte.ticketbooking.dto.BookingResponse;
import com.incubyte.ticketbooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/events/{id}/book")
    public ResponseEntity<BookingResponse> bookTickets(
            @PathVariable Long id,
            @Valid @RequestBody BookingRequest request,
            Principal principal
    ) {

        BookingResponse response =
                bookingService.bookTickets(
                        id,
                        request.tickets(),
                        principal.getName()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/bookings/me")
    public List<BookingResponse> getMyBookings(
            Principal principal
    ) {

        return bookingService.getMyBookings(
                principal.getName()
        );
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancelBooking(
            @PathVariable Long id,
            Principal principal
    ) {

        return bookingService.cancelBooking(
                id,
                principal.getName()
        );
    }
}
