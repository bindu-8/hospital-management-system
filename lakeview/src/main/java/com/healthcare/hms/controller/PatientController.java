package com.healthcare.hms.controller;

import com.healthcare.hms.model.Patient;
import com.healthcare.hms.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "*")
public class PatientController {

    @Autowired
    private PatientRepository patientRepository;

    @GetMapping
    public ResponseEntity<java.util.List<Patient>> getAllPatients() {
        return ResponseEntity.ok(patientRepository.findAll());
    }

    @GetMapping("/profile/{id}")
    public ResponseEntity<?> getPatientProfile(@PathVariable Long id) {
        Optional<Patient> patientOpt = patientRepository.findByUserId(id);
        if (patientOpt.isPresent()) {
            return ResponseEntity.ok(patientOpt.get());
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePatient(@PathVariable Long id) {
        Optional<Patient> patientOpt = patientRepository.findById(id);
        if (patientOpt.isPresent()) {
            patientRepository.deleteById(id);
            return ResponseEntity.ok(java.util.Map.of("message", "Patient deleted successfully"));
        }
        return ResponseEntity.notFound().build();
    }
}
