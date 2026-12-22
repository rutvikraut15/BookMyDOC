package com.bookmydoc.service;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookmydoc.dto.PatientRequestDTO;
import com.bookmydoc.dto.PatientResponseDTO;
import com.bookmydoc.entity.Patient;
import com.bookmydoc.exception.AppointmentConflictException;
import com.bookmydoc.repository.PatientRepository;

@Service
public class PatientService {

    private static final Logger logger = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;
    private final ModelMapper modelMapper;

    public PatientService(PatientRepository patientRepository, ModelMapper modelMapper) {
        this.patientRepository = patientRepository;
        this.modelMapper = modelMapper;
    }

    @Transactional(readOnly = true)
    public List<PatientResponseDTO> getAllPatients() {
        return patientRepository.findAll().stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public PatientResponseDTO createPatient(PatientRequestDTO request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (patientRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppointmentConflictException("A patient with this email already exists");
        }

        Patient patient = Patient.builder()
                .name(request.getName().trim())
                .phone(request.getPhone().trim())
                .email(normalizedEmail)
                .build();

        Patient savedPatient = patientRepository.saveAndFlush(patient);
        logger.info("Created patientId={} name={} email={}",
                savedPatient.getId(), savedPatient.getName(), savedPatient.getEmail());

        return toDTO(savedPatient);
    }

    private PatientResponseDTO toDTO(Patient patient) {
        return modelMapper.map(patient, PatientResponseDTO.class);
    }
}
