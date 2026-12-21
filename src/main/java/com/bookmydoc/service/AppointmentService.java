package com.bookmydoc.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookmydoc.dto.AppointmentRequestDTO;
import com.bookmydoc.dto.AppointmentResponseDTO;
import com.bookmydoc.entity.Appointment;
import com.bookmydoc.entity.AppointmentStatus;
import com.bookmydoc.entity.Doctor;
import com.bookmydoc.entity.Patient;
import com.bookmydoc.exception.AppointmentConflictException;
import com.bookmydoc.exception.ResourceNotFoundException;
import com.bookmydoc.repository.AppointmentRepository;
import com.bookmydoc.repository.DoctorRepository;
import com.bookmydoc.repository.PatientRepository;

@Service
public class AppointmentService {

    private static final Logger logger = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    @Transactional
    public AppointmentResponseDTO bookAppointment(AppointmentRequestDTO request) {
        validateAppointmentTime(request.getAppointmentTime());

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor not found with id: " + request.getDoctorId()));

        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient not found with id: " + request.getPatientId()));

        // Application-level check gives a clear error message for normal duplicate requests.
        // However, two concurrent requests can both pass this check before either commits.
        // The PostgreSQL partial unique index (unique_active_doctor_appointment) is the final
        // safeguard that rejects the second insert with a constraint violation (mapped to 409).
        boolean slotTaken = appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatus(
                doctor.getId(),
                request.getAppointmentTime(),
                AppointmentStatus.BOOKED);

        if (slotTaken) {
            logger.warn("Booking conflict detected for doctorId={} at time={}",
                    doctor.getId(), request.getAppointmentTime());
            throw new AppointmentConflictException("Doctor already has an appointment at this time");
        }

        Appointment appointment = Appointment.builder()
                .doctor(doctor)
                .patient(patient)
                .appointmentTime(request.getAppointmentTime())
                .status(AppointmentStatus.BOOKED)
                .createdAt(LocalDateTime.now())
                .build();

        // saveAndFlush forces the INSERT immediately inside the transaction so any
        // unique-index violation from a concurrent booking is raised right away.
        Appointment savedAppointment = appointmentRepository.saveAndFlush(appointment);

        logger.info("Booked appointmentId={} for doctorId={} and patientId={} at {}",
                savedAppointment.getId(), doctor.getId(), patient.getId(), savedAppointment.getAppointmentTime());

        return toResponseDTO(savedAppointment);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> getAppointmentsByPatient(Long patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found with id: " + patientId);
        }

        return appointmentRepository.findByPatientId(patientId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Transactional
    public AppointmentResponseDTO cancelAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Appointment not found with id: " + appointmentId));

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            logger.warn("Attempted to cancel already cancelled appointmentId={}", appointmentId);
            throw new AppointmentConflictException("Appointment is already cancelled");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment updatedAppointment = appointmentRepository.save(appointment);

        logger.info("Cancelled appointmentId={} for doctorId={} at {}",
                updatedAppointment.getId(),
                updatedAppointment.getDoctor().getId(),
                updatedAppointment.getAppointmentTime());

        return toResponseDTO(updatedAppointment);
    }

    private void validateAppointmentTime(LocalDateTime appointmentTime) {
        if (appointmentTime == null || !appointmentTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time must be in the future");
        }
    }

    private AppointmentResponseDTO toResponseDTO(Appointment appointment) {
        return AppointmentResponseDTO.builder()
                .appointmentId(appointment.getId())
                .doctorId(appointment.getDoctor().getId())
                .doctorName(appointment.getDoctor().getName())
                .doctorSpecialty(appointment.getDoctor().getSpecialty())
                .patientId(appointment.getPatient().getId())
                .patientName(appointment.getPatient().getName())
                .appointmentTime(appointment.getAppointmentTime())
                .status(appointment.getStatus())
                .createdAt(appointment.getCreatedAt())
                .build();
    }
}
