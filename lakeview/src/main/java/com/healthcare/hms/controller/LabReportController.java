package com.healthcare.hms.controller;

import com.healthcare.hms.model.LabReport;
import com.healthcare.hms.model.Patient;
import com.healthcare.hms.repository.LabReportRepository;
import com.healthcare.hms.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/lab-reports")
@CrossOrigin(origins = "*")
public class LabReportController {

    @Autowired
    private LabReportRepository labReportRepository;

    @Autowired
    private PatientRepository patientRepository;

    @GetMapping("/patient/{userId}")
    public ResponseEntity<List<LabReport>> getPatientLabReports(@PathVariable Long userId) {
        Optional<Patient> patientOpt = patientRepository.findByUserId(userId);
        if (patientOpt.isPresent()) {
            List<LabReport> reports = labReportRepository.findByPatientId(patientOpt.get().getId());
            return ResponseEntity.ok(reports);
        }
        return ResponseEntity.notFound().build();
    }
}
