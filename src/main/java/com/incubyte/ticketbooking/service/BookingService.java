package com.incubyte.ticketbooking.service;

import com.incubyte.ticketbooking.Enum.BookingStatus;
import com.incubyte.ticketbooking.dto.BookingResponse;
import com.incubyte.ticketbooking.entity.Booking;
import com.incubyte.ticketbooking.entity.Event;
import com.incubyte.ticketbooking.entity.User;
import com.incubyte.ticketbooking.repository.BookingRepository;
import com.incubyte.ticketbooking.repository.EventRepository;
import com.incubyte.ticketbooking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public BookingResponse bookTickets(
            Long eventId,
            Integer tickets,
            String email
    ) {

        if (tickets == null || tickets < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one ticket is required"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"
                        )
                );

        Event event = eventRepository
                .findByIdForUpdate(eventId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found"
                        )
                );

        if (!event.getDateTime().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot book a past event"
            );
        }

        if (tickets > event.getSeatsAvailable()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient seats available"
            );
        }

        BigDecimal totalPrice = event.getTicketPrice()
                .multiply(BigDecimal.valueOf(tickets));

        event.setSeatsAvailable(
                event.getSeatsAvailable() - tickets
        );

        eventRepository.save(event);

        Booking booking = Booking.builder()
                .user(user)
                .event(event)
                .tickets(tickets)
                .totalPrice(totalPrice)
                .bookingDate(Instant.now())
                .status(BookingStatus.CONFIRMED)
                .build();

        Booking savedBooking =
                bookingRepository.save(booking);

        return BookingResponse.from(savedBooking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(
            String email
    ) {

        return bookingRepository
                .findByUserEmailOrderByBookingDateDesc(email)
                .stream()
                .map(BookingResponse::from)
                .toList();
    }

    @Transactional
    public BookingResponse cancelBooking(
            Long bookingId,
            String email
    ) {

        Booking booking = bookingRepository
                .findByIdForUpdate(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"
                        )
                );

        if (!booking.getUser().getEmail().equals(email)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only cancel your own booking"
            );
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking already cancelled"
            );
        }

        Event event = eventRepository
                .findByIdForUpdate(
                        booking.getEvent().getId()
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found"
                        )
                );

        if (!event.getDateTime().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot cancel after the event starts"
            );
        }

        event.setSeatsAvailable(
                Math.addExact(
                        event.getSeatsAvailable(),
                        booking.getTickets().longValue()
                )
        );

        booking.setStatus(BookingStatus.CANCELLED);

        eventRepository.save(event);
        bookingRepository.save(booking);

        return BookingResponse.from(booking);
    }
}
