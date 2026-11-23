
package com.multi.multistop.service;

import com.multi.multistop.dto.request.DriverRequestDTO;
import com.multi.multistop.dto.response.DriverResponseDTO;
import com.multi.multistop.entity.Driver;
import com.multi.multistop.mapper.DriverMapper;
import com.multi.multistop.repository.DriverRepository;
import com.multi.multistop.service.imp.DriverServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class DriverServiceImplTest {

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private DriverMapper driverMapper;

    @InjectMocks
    private DriverServiceImpl driverService;

    @Test
    void shouldCreateDriverSuccessfully() {

        DriverRequestDTO request = new DriverRequestDTO(
                "Amine",
                "Ayoub",
                "ayoub@example.com",
                "0612345678",
                "LIC123"
        );

        Driver driver = new Driver();

        DriverResponseDTO response = new DriverResponseDTO(
                1L,
                "Amine",
                "Ayoub",
                "ayoub@example.com",
                "0612345678",
                "LIC123"
        );

        when(driverMapper.toEntity(request)).thenReturn(driver);
        when(driverRepository.save(driver)).thenReturn(driver);
        when(driverMapper.toResponseDTO(driver)).thenReturn(response);

        DriverResponseDTO result = driverService.create(request);

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("ayoub@example.com", result.email());

        verify(driverRepository).save(driver);
    }

    @Test
    void shouldRejectDuplicateEmail() {

        DriverRequestDTO request = new DriverRequestDTO(
                "Amine",
                "Ayoub",
                "ayoub@example.com",
                "0612345678",
                "LIC123"
        );

        when(driverRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> driverService.create(request)
        );

        verify(driverRepository, never()).save(any(Driver.class));
    }

    @Test
    void shouldRejectDuplicateLicenseNumber() {

        DriverRequestDTO request = new DriverRequestDTO(
                "Amine",
                "Ayoub",
                "ayoub@example.com",
                "0612345678",
                "LIC123"
        );

        when(driverRepository.existsByLicenseNumber(
                request.licenseNumber()
        )).thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> driverService.create(request)
        );

        verify(driverRepository, never()).save(any(Driver.class));
    }


    @Test
    void shouldReturnDriverById() {

        Driver driver = new Driver();
        driver.setId(1L);

        DriverResponseDTO response = new DriverResponseDTO(
                1L, "Amine", "Ayoub",
                "ayoub@example.com", "0612345678", "LIC123"
        );

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        when(driverMapper.toResponseDTO(driver))
                .thenReturn(response);

        DriverResponseDTO result = driverService.getById(1L);

        assertEquals(1L, result.id());
        assertEquals("ayoub@example.com", result.email());

        verify(driverRepository).findById(1L);
    }

    @Test
    void shouldThrowWhenDriverNotFound() {

        when(driverRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> driverService.getById(999L)
        );

        verify(driverMapper, never()).toResponseDTO(any());
    }

    @Test
    void shouldReturnAllDrivers() {

        Driver driver1 = new Driver();
        driver1.setId(1L);

        Driver driver2 = new Driver();
        driver2.setId(2L);

        DriverResponseDTO response1 = new DriverResponseDTO(
                1L, "Amine", "Ayoub",
                "ayoub@example.com", "0612345678", "LIC123"
        );

        DriverResponseDTO response2 = new DriverResponseDTO(
                2L, "Bennani", "Sara",
                "sara@example.com", "0622334455", "LIC456"
        );

        when(driverRepository.findAll())
                .thenReturn(List.of(driver1, driver2));

        when(driverMapper.toResponseDTO(driver1))
                .thenReturn(response1);

        when(driverMapper.toResponseDTO(driver2))
                .thenReturn(response2);

        List<DriverResponseDTO> result = driverService.getAll();

        assertEquals(2, result.size());
        assertEquals("ayoub@example.com", result.get(0).email());
        assertEquals("sara@example.com", result.get(1).email());

        verify(driverRepository).findAll();
    }

    @Test
    void shouldUpdateDriverSuccessfully() {

        Driver driver = new Driver();
        driver.setId(1L);
        driver.setFirstName("OldName");

        DriverRequestDTO request = new DriverRequestDTO(
                "Amine", "Ayoub",
                "ayoub@example.com", "0612345678", "LIC123"
        );

        DriverResponseDTO response = new DriverResponseDTO(
                1L, "Amine", "Ayoub",
                "ayoub@example.com", "0612345678", "LIC123"
        );

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        when(driverRepository.save(driver))
                .thenReturn(driver);

        when(driverMapper.toResponseDTO(driver))
                .thenReturn(response);

        DriverResponseDTO result = driverService.update(1L, request);

        assertEquals("Ayoub", result.firstName());
        assertEquals("Ayoub", driver.getFirstName());
        assertEquals("LIC123", driver.getLicenseNumber());

        verify(driverRepository).save(driver);
    }

    @Test
    void shouldDeleteDriverSuccessfully() {

        Driver driver = new Driver();
        driver.setId(1L);

        when(driverRepository.findById(1L))
                .thenReturn(Optional.of(driver));

        driverService.delete(1L);

        verify(driverRepository).delete(driver);
    }

}
