package com.bookmydoc.service;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookmydoc.dto.DoctorResponseDTO;
import com.bookmydoc.entity.Doctor;
import com.bookmydoc.exception.ResourceNotFoundException;
import com.bookmydoc.repository.DoctorRepository;

@Service
public class DoctorService {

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

    private DoctorResponseDTO toDTO(Doctor doctor) {
        return modelMapper.map(doctor, DoctorResponseDTO.class);
    }
}
