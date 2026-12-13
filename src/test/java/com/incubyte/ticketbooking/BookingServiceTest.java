package com.incubyte.ticketbooking;


import com.incubyte.ticketbooking.Enum.BookingStatus;
import com.incubyte.ticketbooking.Enum.Role;
import com.incubyte.ticketbooking.dto.BookingResponse;
import com.incubyte.ticketbooking.entity.Booking;
import com.incubyte.ticketbooking.entity.Event;
import com.incubyte.ticketbooking.entity.User;
import com.incubyte.ticketbooking.repository.BookingRepository;
import com.incubyte.ticketbooking.repository.EventRepository;
import com.incubyte.ticketbooking.repository.UserRepository;
import com.incubyte.ticketbooking.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BookingService bookingService;

    private Event event;
    private User user;
    private Booking booking;

    @BeforeEach
    void setUp() {

        user = User.builder()
                .id(1L)
                .email("user@example.com")
                .role(Role.USER)
                .build();

        event = Event.builder()
                .id(1L)
                .eventCode("EVT001")
                .name("Music Concert")
                .venue("Mumbai")
                .category("Concert")
                .dateTime(
                        Instant.now().plus(5, ChronoUnit.DAYS)
                )
                .ticketPrice(new BigDecimal("500.00"))
                .seatsAvailable(10L)
                .build();

        booking = Booking.builder()
                .id(1L)
                .user(user)
                .event(event)
                .tickets(2)
                .totalPrice(new BigDecimal("1000.00"))
                .bookingDate(Instant.now())
                .status(BookingStatus.CONFIRMED)
                .build();
    }

    @Test
    void shouldBookTicketsSuccessfully() {

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        BookingResponse response =
                bookingService.bookTickets(
                        1L,
                        2,
                        user.getEmail()
                );

        assertEquals(8L, event.getSeatsAvailable());
        assertEquals(2, response.tickets());

        assertEquals(
                new BigDecimal("1000.00"),
                response.totalPrice()
        );

        assertEquals(
                BookingStatus.CONFIRMED,
                response.status()
        );

        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void shouldRejectZeroTickets() {

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.bookTickets(
                        1L,
                        0,
                        user.getEmail()
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(10L, event.getSeatsAvailable());

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void shouldRejectNegativeTickets() {

        assertThrows(
                ResponseStatusException.class,
                () -> bookingService.bookTickets(
                        1L,
                        -2,
                        user.getEmail()
                )
        );

        assertEquals(10L, event.getSeatsAvailable());
    }

    @Test
    void shouldRejectInsufficientSeats() {

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.bookTickets(
                        1L,
                        20,
                        user.getEmail()
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(10L, event.getSeatsAvailable());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void shouldRejectPastEventBooking() {

        event.setDateTime(
                Instant.now().minus(1, ChronoUnit.DAYS)
        );

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.bookTickets(
                        1L,
                        2,
                        user.getEmail()
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(10L, event.getSeatsAvailable());
    }

    @Test
    void shouldCancelBookingAndRestoreSeats() {

        event.setSeatsAvailable(8L);

        when(bookingRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(booking));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        BookingResponse response =
                bookingService.cancelBooking(
                        1L,
                        user.getEmail()
                );

        assertEquals(
                BookingStatus.CANCELLED,
                response.status()
        );

        assertEquals(10L, event.getSeatsAvailable());

        verify(bookingRepository).save(booking);
    }

    @Test
    void shouldPreventDoubleCancellation() {

        booking.setStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(booking));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(
                        1L,
                        user.getEmail()
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldPreventCancellationByAnotherUser() {

        when(bookingRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(booking));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(
                        1L,
                        "other@example.com"
                )
        );

        assertEquals(403, exception.getStatusCode().value());

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRejectCancellationAfterEventStarts() {

        event.setDateTime(
                Instant.now().minus(1, ChronoUnit.DAYS)
        );

        when(bookingRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(booking));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(
                        1L,
                        user.getEmail()
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        assertEquals(
                BookingStatus.CONFIRMED,
                booking.getStatus()
        );
    }
}
