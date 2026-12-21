package com.bookmydoc.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bookmydoc.dto.AppointmentRequestDTO;
import com.bookmydoc.dto.AppointmentResponseDTO;
import com.bookmydoc.entity.Appointment;
import com.bookmydoc.entity.AppointmentStatus;
import com.bookmydoc.entity.Doctor;
import com.bookmydoc.entity.Patient;
import com.bookmydoc.exception.AppointmentConflictException;
import com.bookmydoc.repository.AppointmentRepository;
import com.bookmydoc.repository.DoctorRepository;
import com.bookmydoc.repository.PatientRepository;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private AppointmentService appointmentService;

    @Test
    void testBookAppointmentSuccess() {
        Doctor doctor = Doctor.builder()
                .id(1L)
                .name("Dr. Ananya Sharma")
                .specialty("Cardiology")
                .consultationFee(new BigDecimal("1200.00"))
                .experienceInYears(12)
                .build();

        Patient patient = Patient.builder()
                .id(2L)
                .name("Sneha Verma")
                .phone("9876501234")
                .email("sneha.verma@example.com")
                .build();

        LocalDateTime futureTime = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        AppointmentRequestDTO request = AppointmentRequestDTO.builder()
                .doctorId(1L)
                .patientId(2L)
                .appointmentTime(futureTime)
                .build();

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                1L, futureTime, AppointmentStatus.BOOKED)).thenReturn(false);
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        AppointmentResponseDTO response = appointmentService.bookAppointment(request);

        verify(appointmentRepository).saveAndFlush(any(Appointment.class));
        assertNotNull(response);
        assertEquals(10L, response.getAppointmentId());
        assertEquals(1L, response.getDoctorId());
        assertEquals("Dr. Ananya Sharma", response.getDoctorName());
        assertEquals("Cardiology", response.getDoctorSpecialty());
        assertEquals(2L, response.getPatientId());
        assertEquals("Sneha Verma", response.getPatientName());
        assertEquals(futureTime, response.getAppointmentTime());
        assertEquals(AppointmentStatus.BOOKED, response.getStatus());
        assertNotNull(response.getCreatedAt());
    }

    @Test
    void testBookAppointmentDoubleBookingThrowsConflict() {
        Doctor doctor = Doctor.builder()
                .id(1L)
                .name("Dr. Ananya Sharma")
                .specialty("Cardiology")
                .consultationFee(new BigDecimal("1200.00"))
                .experienceInYears(12)
                .build();

        Patient patient = Patient.builder()
                .id(2L)
                .name("Sneha Verma")
                .phone("9876501234")
                .email("sneha.verma@example.com")
                .build();

        LocalDateTime futureTime = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        AppointmentRequestDTO request = AppointmentRequestDTO.builder()
                .doctorId(1L)
                .patientId(2L)
                .appointmentTime(futureTime)
                .build();

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                1L, futureTime, AppointmentStatus.BOOKED)).thenReturn(true);

        assertThrows(AppointmentConflictException.class,
                () -> appointmentService.bookAppointment(request));

        verify(appointmentRepository, never()).saveAndFlush(any(Appointment.class));
    }

    @Test
    void testBookAppointmentInThePastThrowsException() {
        LocalDateTime pastTime = LocalDateTime.now().minusDays(1);
        AppointmentRequestDTO request = AppointmentRequestDTO.builder()
                .doctorId(1L)
                .patientId(2L)
                .appointmentTime(pastTime)
                .build();

        assertThrows(IllegalArgumentException.class,
                () -> appointmentService.bookAppointment(request));

        verify(appointmentRepository, never()).saveAndFlush(any(Appointment.class));
    }

    @Test
    void testCancelAppointmentUpdatesStatusToCancelled() {
        Doctor doctor = Doctor.builder()
                .id(1L)
                .name("Dr. Ananya Sharma")
                .specialty("Cardiology")
                .build();

        Patient patient = Patient.builder()
                .id(2L)
                .name("Sneha Verma")
                .build();

        LocalDateTime futureTime = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        Appointment existing = Appointment.builder()
                .id(5L)
                .doctor(doctor)
                .patient(patient)
                .appointmentTime(futureTime)
                .status(AppointmentStatus.BOOKED)
                .createdAt(LocalDateTime.now())
                .build();

        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponseDTO response = appointmentService.cancelAppointment(5L);

        assertEquals(AppointmentStatus.CANCELLED, response.getStatus());
        verify(appointmentRepository).save(existing);
    }

    @Test
    void testCancelAlreadyCancelledAppointmentThrowsConflict() {
        Appointment existing = Appointment.builder()
                .id(5L)
                .status(AppointmentStatus.CANCELLED)
                .build();

        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));

        assertThrows(AppointmentConflictException.class,
                () -> appointmentService.cancelAppointment(5L));

        verify(appointmentRepository, never()).save(any(Appointment.class));
    }
}
