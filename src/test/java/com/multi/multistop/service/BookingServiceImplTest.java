
package com.multi.multistop.service;

import com.multi.multistop.dto.request.BookingRequestDTO;
import com.multi.multistop.dto.response.BookingResponseDTO;
import com.multi.multistop.entity.*;
import com.multi.multistop.enums.BookingStatus;
import com.multi.multistop.enums.TripStatus;
import com.multi.multistop.exception.BusinessException;
import com.multi.multistop.exception.ResourceNotFoundException;
import com.multi.multistop.mapper.BookingMapper;
import com.multi.multistop.repository.*;
import com.multi.multistop.service.imp.BookingServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private TripRepository tripRepository;

    @Mock
    private StoppingPointRepository stoppingPointRepository;

    @Mock
    private BookingMapper bookingMapper;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private BookingRequestDTO request() {
        return new BookingRequestDTO(
                1L, 10L, 100L, 200L, 2
        );
    }

    private Passenger passenger() {
        Passenger passenger = new Passenger();
        passenger.setId(1L);
        return passenger;
    }

    private Trip trip() {
        Trip trip = new Trip();
        trip.setId(10L);
        trip.setSeatsOffered(4);
        trip.setStatus(TripStatus.PUBLISHED);
        return trip;
    }

    private StoppingPoint point(
            Long id,
            Trip trip,
            int order,
            int price,
            int hours
    ) {
        StoppingPoint point = new StoppingPoint();
        point.setId(id);
        point.setTrip(trip);
        point.setPointOrder(order);
        point.setPriceFromDeparture(
                BigDecimal.valueOf(price)
        );
        point.setPassingTime(
                LocalDateTime.now().plusHours(hours)
        );
        return point;
    }

    private BookingResponseDTO response(Booking booking) {
        return new BookingResponseDTO(
                booking.getId(),
                booking.getPassenger().getId(),
                booking.getTrip().getId(),
                booking.getPickUpPoint().getId(),
                booking.getDropOffPoint().getId(),
                booking.getNumberOfSeats(),
                booking.getTotalAmount(),
                booking.getBookingDate(),
                booking.getStatus()
        );
    }

    private void mockValidBookingDependencies(Trip trip) {

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger()));

        when(tripRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(trip));

        when(stoppingPointRepository.findById(100L))
                .thenReturn(Optional.of(
                        point(100L, trip, 1, 0, 48)
                ));

        when(stoppingPointRepository.findById(200L))
                .thenReturn(Optional.of(
                        point(200L, trip, 2, 60, 50)
                ));
    }

    private void mockBookingMapper() {

        when(bookingMapper.toEntity(any(BookingRequestDTO.class)))
                .thenAnswer(invocation -> {
                    BookingRequestDTO dto =
                            invocation.getArgument(0);

                    Booking booking = new Booking();
                    booking.setNumberOfSeats(
                            dto.numberOfSeats()
                    );

                    return booking;
                });

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> {
                    Booking booking = invocation.getArgument(0);
                    booking.setId(99L);
                    return booking;
                });

        when(bookingMapper.toResponseDTO(any(Booking.class)))
                .thenAnswer(invocation ->
                        response(invocation.getArgument(0))
                );
    }

    // TEST 1: CREATE BOOKING

    @Test
    void shouldCreateBookingSuccessfully() {

        Trip trip = trip();
        mockValidBookingDependencies(trip);
        mockBookingMapper();

        BookingResponseDTO result =
                bookingService.create(request());

        assertNotNull(result);
        assertEquals(99L, result.id());
        assertEquals(BookingStatus.CONFIRMED, result.status());
        assertEquals(2, result.numberOfSeats());

        assertEquals(
                0,
                new BigDecimal("120")
                        .compareTo(result.totalAmount())
        );

        verify(bookingRepository)
                .save(any(Booking.class));
    }

    // TEST 2: UNKNOWN PASSENGER

    @Test
    void shouldRejectUnknownPassenger() {

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 3: UNKNOWN TRIP

    @Test
    void shouldRejectUnknownTrip() {

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger()));

        when(tripRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 4: UNPUBLISHED TRIP

    @Test
    void shouldRejectUnpublishedTrip() {

        Trip trip = trip();
        trip.setStatus(TripStatus.CANCELLED);

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger()));

        when(tripRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(trip));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 5: PICKUP FROM ANOTHER TRIP

    @Test
    void shouldRejectPickupFromAnotherTrip() {

        Trip trip = trip();

        Trip otherTrip = new Trip();
        otherTrip.setId(20L);

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger()));

        when(tripRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(trip));

        when(stoppingPointRepository.findById(100L))
                .thenReturn(Optional.of(
                        point(100L, otherTrip, 1, 0, 48)
                ));

        when(stoppingPointRepository.findById(200L))
                .thenReturn(Optional.of(
                        point(200L, trip, 2, 60, 50)
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 6: INVALID STOP ORDER

    @Test
    void shouldRejectPickupAfterDropoff() {

        Trip trip = trip();

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger()));

        when(tripRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(trip));

        when(stoppingPointRepository.findById(100L))
                .thenReturn(Optional.of(
                        point(100L, trip, 3, 80, 48)
                ));

        when(stoppingPointRepository.findById(200L))
                .thenReturn(Optional.of(
                        point(200L, trip, 2, 60, 50)
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 7: INSUFFICIENT SEATS

    @Test
    void shouldRejectInsufficientSeats() {

        Trip trip = trip();
        mockValidBookingDependencies(trip);

        Booking existing = new Booking();
        existing.setNumberOfSeats(3);

        when(bookingRepository.findByTripIdAndStatus(
                10L, BookingStatus.CONFIRMED
        )).thenReturn(List.of(existing));

        assertThrows(
                BusinessException.class,
                () -> bookingService.create(request())
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 8: ZERO SEATS

    @Test
    void shouldRejectZeroSeats() {

        BookingRequestDTO invalid =
                new BookingRequestDTO(
                        1L, 10L, 100L, 200L, 0
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.create(invalid)
        );

        verifyNoInteractions(bookingRepository);
    }

    // TEST 9: FARE CALCULATION

    @Test
    void shouldCalculateCorrectFare() {

        Trip trip = trip();
        mockValidBookingDependencies(trip);
        mockBookingMapper();

        BookingResponseDTO result =
                bookingService.create(request());

        assertNotNull(result);

        assertEquals(
                0,
                new BigDecimal("120")
                        .compareTo(result.totalAmount())
        );
    }

    // TEST 10: GET BOOKING BY ID

    @Test
    void shouldReturnBookingById() {

        Booking booking = new Booking();
        booking.setId(99L);

        BookingResponseDTO dto = new BookingResponseDTO(
                99L, 1L, 10L, 100L, 200L,
                2, new BigDecimal("120"),
                LocalDateTime.now(),
                BookingStatus.CONFIRMED
        );

        when(bookingRepository.findById(99L))
                .thenReturn(Optional.of(booking));

        when(bookingMapper.toResponseDTO(booking))
                .thenReturn(dto);

        BookingResponseDTO result =
                bookingService.getById(99L);

        assertEquals(99L, result.id());
    }

    // TEST 11: GET ALL BOOKINGS

    @Test
    void shouldReturnAllBookings() {

        Booking booking = new Booking();
        booking.setId(99L);

        when(bookingRepository.findAll())
                .thenReturn(List.of(booking));

        when(bookingMapper.toResponseDTO(booking))
                .thenReturn(new BookingResponseDTO(
                        99L, 1L, 10L, 100L, 200L,
                        2, new BigDecimal("120"),
                        LocalDateTime.now(),
                        BookingStatus.CONFIRMED
                ));

        List<BookingResponseDTO> result =
                bookingService.getAll();

        assertEquals(1, result.size());
    }

    // TEST 12: GET BOOKINGS BY PASSENGER

    @Test
    void shouldReturnBookingsByPassenger() {

        Booking booking = new Booking();

        when(bookingRepository.findByPassengerId(1L))
                .thenReturn(List.of(booking));

        when(bookingMapper.toResponseDTO(booking))
                .thenReturn(new BookingResponseDTO(
                        99L, 1L, 10L, 100L, 200L,
                        2, new BigDecimal("120"),
                        LocalDateTime.now(),
                        BookingStatus.CONFIRMED
                ));

        List<BookingResponseDTO> result =
                bookingService.getByPassengerId(1L);

        assertEquals(1, result.size());
    }

    // TEST 13: GET BOOKINGS BY TRIP

    @Test
    void shouldReturnBookingsByTrip() {

        Booking booking = new Booking();

        when(bookingRepository.findByTripId(10L))
                .thenReturn(List.of(booking));

        when(bookingMapper.toResponseDTO(booking))
                .thenReturn(new BookingResponseDTO(
                        99L, 1L, 10L, 100L, 200L,
                        2, new BigDecimal("120"),
                        LocalDateTime.now(),
                        BookingStatus.CONFIRMED
                ));

        List<BookingResponseDTO> result =
                bookingService.getByTripId(10L);

        assertEquals(1, result.size());
    }

    // TEST 14: CANCEL BOOKING SUCCESSFULLY

    @Test
    void shouldCancelBookingSuccessfully() {

        Trip trip = trip();

        Booking booking = new Booking();
        booking.setId(99L);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPickUpPoint(
                point(100L, trip, 1, 0, 48)
        );

        when(bookingRepository.findById(99L))
                .thenReturn(Optional.of(booking));

        when(bookingRepository.save(booking))
                .thenReturn(booking);

        BookingResponseDTO dto = new BookingResponseDTO(
                99L, 1L, 10L, 100L, 200L,
                2, new BigDecimal("120"),
                LocalDateTime.now(),
                BookingStatus.CANCELLED
        );

        when(bookingMapper.toResponseDTO(booking))
                .thenReturn(dto);

        BookingResponseDTO result =
                bookingService.cancel(99L);

        assertEquals(
                BookingStatus.CANCELLED,
                result.status()
        );

        assertEquals(
                BookingStatus.CANCELLED,
                booking.getStatus()
        );

        verify(bookingRepository).save(booking);
    }

    // TEST 15: ALREADY CANCELLED

    @Test
    void shouldRejectAlreadyCancelledBooking() {

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CANCELLED);

        when(bookingRepository.findById(99L))
                .thenReturn(Optional.of(booking));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancel(99L)
        );

        verify(bookingRepository, never())
                .save(any());
    }

    // TEST 16: CANCELLATION WITHIN 24 HOURS

    @Test
    void shouldRejectCancellationWithin24Hours() {

        Trip trip = trip();

        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPickUpPoint(
                point(100L, trip, 1, 0, 12)
        );

        when(bookingRepository.findById(99L))
                .thenReturn(Optional.of(booking));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancel(99L)
        );

        verify(bookingRepository, never())
                .save(any());
    }
}
