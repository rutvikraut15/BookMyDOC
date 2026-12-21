package com.bookmydoc.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bookmydoc.entity.Appointment;
import com.bookmydoc.entity.AppointmentStatus;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientId(Long patientId);

    boolean existsByDoctorIdAndAppointmentTimeAndStatus(
            Long doctorId,
            LocalDateTime appointmentTime,
            AppointmentStatus status
    );
}
