
package com.multi.multistop.service;

import com.multi.multistop.dto.request.PassengerRequestDTO;
import com.multi.multistop.dto.response.PassengerResponseDTO;
import com.multi.multistop.entity.Passenger;
import com.multi.multistop.mapper.PassengerMapper;
import com.multi.multistop.repository.PassengerRepository;
import com.multi.multistop.service.imp.PassengerServiceImpl;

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
class PassengerServiceImplTest {

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private PassengerMapper passengerMapper;

    @InjectMocks
    private PassengerServiceImpl passengerService;

    @Test
    void shouldCreatePassengerSuccessfully() {

        PassengerRequestDTO request = new PassengerRequestDTO(
                "Bennani", "Sara",
                "sara@example.com", "0611223344"
        );

        Passenger passenger = new Passenger();
        passenger.setId(1L);

        PassengerResponseDTO response = new PassengerResponseDTO(
                1L, "Bennani", "Sara",
                "sara@example.com", "0611223344"
        );

        when(passengerMapper.toEntity(request))
                .thenReturn(passenger);

        when(passengerRepository.save(passenger))
                .thenReturn(passenger);

        when(passengerMapper.toResponseDTO(passenger))
                .thenReturn(response);

        PassengerResponseDTO result = passengerService.create(request);

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("sara@example.com", result.email());

        verify(passengerRepository).save(passenger);
    }

    @Test
    void shouldRejectDuplicateEmail() {

        PassengerRequestDTO request = new PassengerRequestDTO(
                "Bennani", "Sara",
                "sara@example.com", "0611223344"
        );

        when(passengerRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> passengerService.create(request)
        );

        verify(passengerRepository, never())
                .save(any(Passenger.class));
    }

    @Test
    void shouldReturnPassengerById() {

        Passenger passenger = new Passenger();
        passenger.setId(1L);

        PassengerResponseDTO response = new PassengerResponseDTO(
                1L, "Bennani", "Sara",
                "sara@example.com", "0611223344"
        );

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger));

        when(passengerMapper.toResponseDTO(passenger))
                .thenReturn(response);

        PassengerResponseDTO result = passengerService.getById(1L);

        assertEquals(1L, result.id());
        assertEquals("Sara", result.firstName());
    }

    @Test
    void shouldRejectUnknownPassenger() {

        when(passengerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> passengerService.getById(999L)
        );

        verify(passengerMapper, never())
                .toResponseDTO(any());
    }

    @Test
    void shouldReturnAllPassengers() {

        Passenger passenger1 = new Passenger();
        passenger1.setId(1L);

        Passenger passenger2 = new Passenger();
        passenger2.setId(2L);

        PassengerResponseDTO response1 = new PassengerResponseDTO(
                1L, "Bennani", "Sara",
                "sara@example.com", "0611223344"
        );

        PassengerResponseDTO response2 = new PassengerResponseDTO(
                2L, "Amine", "Ayoub",
                "ayoub@example.com", "0622334455"
        );

        when(passengerRepository.findAll())
                .thenReturn(List.of(passenger1, passenger2));

        when(passengerMapper.toResponseDTO(passenger1))
                .thenReturn(response1);

        when(passengerMapper.toResponseDTO(passenger2))
                .thenReturn(response2);

        List<PassengerResponseDTO> result = passengerService.getAll();

        assertEquals(2, result.size());
        assertEquals("Sara", result.get(0).firstName());
        assertEquals("Ayoub", result.get(1).firstName());
    }

    @Test
    void shouldUpdatePassengerSuccessfully() {

        Passenger passenger = new Passenger();
        passenger.setId(1L);
        passenger.setEmail("old@example.com");

        PassengerRequestDTO request = new PassengerRequestDTO(
                "Bennani", "Sara",
                "new@example.com", "0611223344"
        );

        PassengerResponseDTO response = new PassengerResponseDTO(
                1L, "Bennani", "Sara",
                "new@example.com", "0611223344"
        );

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger));

        when(passengerRepository.save(passenger))
                .thenReturn(passenger);

        when(passengerMapper.toResponseDTO(passenger))
                .thenReturn(response);

        PassengerResponseDTO result = passengerService.update(1L, request);

        assertEquals("new@example.com", result.email());
        assertEquals("new@example.com", passenger.getEmail());
        assertEquals("Sara", passenger.getFirstName());

        verify(passengerRepository).save(passenger);
    }

    @Test
    void shouldDeletePassengerSuccessfully() {

        Passenger passenger = new Passenger();
        passenger.setId(1L);

        when(passengerRepository.findById(1L))
                .thenReturn(Optional.of(passenger));

        passengerService.delete(1L);

        verify(passengerRepository).delete(passenger);
    }
}
