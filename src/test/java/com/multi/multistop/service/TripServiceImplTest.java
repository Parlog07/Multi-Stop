
package com.multi.multistop.service;

import com.multi.multistop.dto.request.StoppingPointRequestDTO;
import com.multi.multistop.dto.request.TripRequestDTO;
import com.multi.multistop.dto.response.TripResponseDTO;
import com.multi.multistop.entity.Driver;
import com.multi.multistop.entity.StoppingPoint;
import com.multi.multistop.entity.Trip;
import com.multi.multistop.entity.Vehicle;
import com.multi.multistop.enums.TripStatus;
import com.multi.multistop.mapper.TripMapper;
import com.multi.multistop.repository.TripRepository;
import com.multi.multistop.repository.VehicleRepository;
import com.multi.multistop.service.imp.TripServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripServiceImplTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private TripMapper tripMapper;

    @InjectMocks
    private TripServiceImpl tripService;

    private StoppingPointRequestDTO stop(
            String city, int order, int hours, int price) {

        return new StoppingPointRequestDTO(
                city,
                order,
                LocalDateTime.now().plusHours(hours),
                BigDecimal.valueOf(price)
        );
    }

    private TripRequestDTO validRequest() {
        return new TripRequestDTO(
                1L,
                3,
                List.of(
                        stop("Marrakech", 1, 48, 0),
                        stop("Benguerir", 2, 49, 40),
                        stop("Casablanca", 3, 51, 100)
                )
        );
    }

    private Vehicle vehicle() {
        Driver driver = new Driver();
        driver.setId(5L);

        Vehicle vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setCapacity(4);
        vehicle.setDriver(driver);

        return vehicle;
    }

    private Trip trip() {
        Trip trip = new Trip();
        trip.setId(10L);
        trip.setSeatsOffered(3);
        trip.setStatus(TripStatus.PUBLISHED);
        trip.setBookings(new ArrayList<>());
        return trip;
    }

    private void mockVehicle() {
        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle()));
    }

    private void expectInvalid(TripRequestDTO request) {
        mockVehicle();

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.create(request)
        );

        verify(tripRepository, never()).save(any());
    }

    @Test
    void shouldCreateTripSuccessfully() {

        TripRequestDTO request = validRequest();
        Vehicle vehicle = vehicle();
        Trip trip = trip();

        StoppingPoint point1 = new StoppingPoint();
        point1.setPointOrder(1);

        StoppingPoint point2 = new StoppingPoint();
        point2.setPointOrder(2);

        StoppingPoint point3 = new StoppingPoint();
        point3.setPointOrder(3);

        trip.setStoppingPoints(
                new ArrayList<>(List.of(point1, point2, point3))
        );

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.of(vehicle));

        when(tripMapper.toEntity(request))
                .thenReturn(trip);

        when(tripRepository.save(trip))
                .thenReturn(trip);

        TripResponseDTO response = new TripResponseDTO(
                10L,
                "Marrakech",
                "Casablanca",
                request.stoppingPoints().get(0).passingTime(),
                3,
                3,
                TripStatus.PUBLISHED,
                5L,
                1L,
                List.of()
        );

        when(tripMapper.toResponseDTO(trip))
                .thenReturn(response);

        TripResponseDTO result = tripService.create(request);

        assertNotNull(result);
        assertEquals(10L, result.id());
        assertEquals(TripStatus.PUBLISHED, result.status());
        assertEquals("Marrakech", trip.getDepartureCity());
        assertEquals("Casablanca", trip.getDestinationCity());
        assertSame(vehicle, trip.getVehicle());
        assertSame(vehicle.getDriver(), trip.getDriver());

        for (StoppingPoint point : trip.getStoppingPoints()) {
            assertSame(trip, point.getTrip());
        }

        verify(tripRepository).save(trip);
    }

    @Test
    void shouldRejectUnknownVehicle() {

        when(vehicleRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> tripService.create(validRequest())
        );

        verify(tripRepository, never()).save(any());
    }

    @Test
    void shouldRejectSeatsExceedingCapacity() {

        TripRequestDTO request = new TripRequestDTO(
                1L, 9, validRequest().stoppingPoints()
        );

        expectInvalid(request);
    }

    @Test
    void shouldRejectMissingStops() {

        expectInvalid(new TripRequestDTO(1L, 3, null));
    }

    @Test
    void shouldRejectSingleStop() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(stop("Marrakech", 1, 48, 0))
        ));
    }

    @Test
    void shouldRejectDuplicateCities() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(
                        stop("Marrakech", 1, 48, 0),
                        stop("Marrakech", 2, 49, 40)
                )
        ));
    }

    @Test
    void shouldRejectInvalidStopOrder() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(
                        stop("Marrakech", 1, 48, 0),
                        stop("Casablanca", 3, 51, 100)
                )
        ));
    }

    @Test
    void shouldRejectNonIncreasingTimes() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(
                        stop("Marrakech", 1, 50, 0),
                        stop("Casablanca", 2, 49, 100)
                )
        ));
    }

    @Test
    void shouldRejectNonIncreasingPrices() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(
                        stop("Marrakech", 1, 48, 0),
                        stop("Casablanca", 2, 49, 0)
                )
        ));
    }

    @Test
    void shouldRejectNonZeroFirstPrice() {

        expectInvalid(new TripRequestDTO(
                1L, 3,
                List.of(
                        stop("Marrakech", 1, 48, 20),
                        stop("Casablanca", 2, 49, 100)
                )
        ));
    }

    @Test
    void shouldReturnTripById() {

        Trip trip = trip();

        when(tripRepository.findById(10L))
                .thenReturn(Optional.of(trip));

        TripResponseDTO response = new TripResponseDTO(
                10L, "Marrakech", "Casablanca",
                LocalDateTime.now().plusDays(2),
                3, 3, TripStatus.PUBLISHED,
                5L, 1L, List.of()
        );

        when(tripMapper.toResponseDTO(trip))
                .thenReturn(response);

        TripResponseDTO result = tripService.getById(10L);

        assertEquals(10L, result.id());
        assertEquals("Marrakech", result.departureCity());
    }

    @Test
    void shouldReturnAllTrips() {

        Trip trip = trip();

        when(tripRepository.findAll())
                .thenReturn(List.of(trip));

        when(tripMapper.toResponseDTO(trip))
                .thenReturn(new TripResponseDTO(
                        10L, "Marrakech", "Casablanca",
                        LocalDateTime.now().plusDays(2),
                        3, 3, TripStatus.PUBLISHED,
                        5L, 1L, List.of()
                ));

        List<TripResponseDTO> result = tripService.getAll();

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).id());
    }

    @Test
    void shouldReturnTripsByDriverId() {

        Trip trip = trip();

        when(tripRepository.findByDriverId(5L))
                .thenReturn(List.of(trip));

        when(tripMapper.toResponseDTO(trip))
                .thenReturn(new TripResponseDTO(
                        10L, "Marrakech", "Casablanca",
                        LocalDateTime.now().plusDays(2),
                        3, 3, TripStatus.PUBLISHED,
                        5L, 1L, List.of()
                ));

        List<TripResponseDTO> result = tripService.getByDriverId(5L);

        assertEquals(1, result.size());
        verify(tripRepository).findByDriverId(5L);
    }
}
