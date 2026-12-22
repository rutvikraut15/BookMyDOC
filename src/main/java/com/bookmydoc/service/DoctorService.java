package com.bookmydoc.service;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookmydoc.dto.DoctorRequestDTO;
import com.bookmydoc.dto.DoctorResponseDTO;
import com.bookmydoc.entity.Doctor;
import com.bookmydoc.exception.ResourceNotFoundException;
import com.bookmydoc.repository.DoctorRepository;

@Service
public class DoctorService {

    private static final Logger logger = LoggerFactory.getLogger(DoctorService.class);

    private final DoctorRepository doctorRepository;
    private final ModelMapper modelMapper;

    public DoctorService(DoctorRepository doctorRepository, ModelMapper modelMapper) {
        this.doctorRepository = doctorRepository;
        this.modelMapper = modelMapper;
    }

    @Transactional(readOnly = true)
    public List<DoctorResponseDTO> getDoctors(String specialty) {
        List<Doctor> doctors;

        if (specialty != null && !specialty.isBlank()) {
            doctors = doctorRepository.findBySpecialtyIgnoreCase(specialty.trim());
        } else {
            doctors = doctorRepository.findAll();
        }

        return doctors.stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponseDTO getDoctorById(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
        return toDTO(doctor);
    }

    @Transactional
    public DoctorResponseDTO createDoctor(DoctorRequestDTO request) {
        Doctor doctor = Doctor.builder()
                .name(request.getName().trim())
                .specialty(request.getSpecialty().trim())
                .consultationFee(request.getConsultationFee())
                .experienceInYears(request.getExperienceInYears())
                .build();

        Doctor savedDoctor = doctorRepository.save(doctor);
        logger.info("Created doctorId={} name={} specialty={}",
                savedDoctor.getId(), savedDoctor.getName(), savedDoctor.getSpecialty());

        return toDTO(savedDoctor);
    }

    private DoctorResponseDTO toDTO(Doctor doctor) {
        return modelMapper.map(doctor, DoctorResponseDTO.class);
    }
}
