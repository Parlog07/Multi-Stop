
package com.multi.multistop.service;

import com.multi.multistop.dto.request.VehicleRequestDTO;
import com.multi.multistop.dto.response.VehicleResponseDTO;
import com.multi.multistop.entity.Driver;
import com.multi.multistop.entity.Vehicle;
import com.multi.multistop.mapper.VehicleMapper;
import com.multi.multistop.repository.DriverRepository;
import com.multi.multistop.repository.TripRepository;
import com.multi.multistop.repository.VehicleRepository;
import com.multi.multistop.service.imp.VehicleServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceImplTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private TripRepository tripRepository;

    @Mock
    private VehicleMapper vehicleMapper;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    private VehicleRequestDTO validRequest() {
        return new VehicleRequestDTO(
                "Dacia", "Logan", "12345-A-6",
                "White", 4, 1L
        );
    }

    private Driver driver() {
        Driver driver = new Driver();
        driver.setId(1L);
        return driver;
    }

    private Vehicle vehicle() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setRegistrationNumber("12345-A-6");
        vehicle.setCapacity(4);
        vehicle.setDriver(driver());
        return vehicle;
    }

    private VehicleResponseDTO response() {
        return new VehicleResponseDTO(
                10L, "Dacia", "Logan",
                "12345-A-6", "White", 4, 1L
        );
    }

    @Test
    void shouldCreateVehicleSuccessfully() {

        VehicleRequestDTO request = validRequest();
        Driver driver = driver();
        Vehicle vehicle = vehicle();

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleMapper.toEntity(request))
                .thenReturn(vehicle);

        when(vehicleRepository.save(vehicle))
                .thenReturn(vehicle);

        when(vehicleMapper.toResponseDTO(vehicle))
                .thenReturn(response());

        VehicleResponseDTO result = vehicleService.create(request);

        assertNotNull(result);
        assertEquals(10L, result.id());
        assertEquals("12345-A-6", result.registrationNumber());
        assertSame(driver, vehicle.getDriver());

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void shouldRejectCapacityGreaterThanEight() {

        VehicleRequestDTO request = new VehicleRequestDTO(
                "Dacia", "Logan", "12345-A-6",
                "White", 9, 1L
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.create(request)
        );

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void shouldRejectCapacityLessThanOne() {

        VehicleRequestDTO request = new VehicleRequestDTO(
                "Dacia", "Logan", "12345-A-6",
                "White", 0, 1L
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.create(request)
        );

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateRegistrationNumber() {

        VehicleRequestDTO request = validRequest();

        when(vehicleRepository.existsByRegistrationNumber(
                request.registrationNumber()
        )).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.create(request)
        );

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void shouldRejectUnknownDriver() {

        when(driverRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.create(validRequest())
        );

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void shouldReturnVehicleById() {

        Vehicle vehicle = vehicle();

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(vehicleMapper.toResponseDTO(vehicle))
                .thenReturn(response());

        VehicleResponseDTO result = vehicleService.getById(10L);

        assertEquals(10L, result.id());
        assertEquals("Dacia", result.make());
    }

    @Test
    void shouldReturnAllVehicles() {

        Vehicle vehicle = vehicle();

        when(vehicleRepository.findAll())
                .thenReturn(List.of(vehicle));

        when(vehicleMapper.toResponseDTO(vehicle))
                .thenReturn(response());

        List<VehicleResponseDTO> result = vehicleService.getAll();

        assertEquals(1, result.size());
        assertEquals("Dacia", result.get(0).make());
    }

    @Test
    void shouldReturnVehiclesByDriverId() {

        Vehicle vehicle = vehicle();

        when(vehicleRepository.findByDriverId(1L))
                .thenReturn(List.of(vehicle));

        when(vehicleMapper.toResponseDTO(vehicle))
                .thenReturn(response());

        List<VehicleResponseDTO> result =
                vehicleService.getByDriverId(1L);

        assertEquals(1, result.size());
        verify(vehicleRepository).findByDriverId(1L);
    }

    @Test
    void shouldUpdateVehicleSuccessfully() {

        Vehicle vehicle = vehicle();
        Driver driver = driver();
        VehicleRequestDTO request = new VehicleRequestDTO(
                "Renault", "Clio", "12345-A-6",
                "Black", 5, 1L
        );

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        when(vehicleRepository.save(vehicle))
                .thenReturn(vehicle);

        when(vehicleMapper.toResponseDTO(vehicle))
                .thenAnswer(invocation -> new VehicleResponseDTO(
                        vehicle.getId(),
                        vehicle.getMake(),
                        vehicle.getModel(),
                        vehicle.getRegistrationNumber(),
                        vehicle.getColor(),
                        vehicle.getCapacity(),
                        vehicle.getDriver().getId()
                ));

        VehicleResponseDTO result =
                vehicleService.update(10L, request);

        assertEquals("Renault", result.make());
        assertEquals("Clio", vehicle.getModel());
        assertEquals(5, vehicle.getCapacity());
        assertSame(driver, vehicle.getDriver());

        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void shouldDeleteVehicleSuccessfully() {

        Vehicle vehicle = vehicle();

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        vehicleService.delete(10L);

        verify(vehicleRepository).delete(vehicle);
    }

    @Test
    void shouldRejectDeletingVehicleAssignedToTrip() {

        Vehicle vehicle = vehicle();

        when(vehicleRepository.findById(10L))
                .thenReturn(Optional.of(vehicle));

        when(tripRepository.existsByVehicleId(10L))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> vehicleService.delete(10L)
        );

        verify(vehicleRepository, never()).delete(any());
    }
}
