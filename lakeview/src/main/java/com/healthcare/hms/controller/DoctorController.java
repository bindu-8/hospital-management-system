package com.healthcare.hms.controller;


import com.healthcare.hms.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/doctors")
@CrossOrigin(origins = "*")
public class DoctorController {

    @Autowired
    private DoctorRepository doctorRepository;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllDoctors() {
        List<Map<String, Object>> doctorsList = doctorRepository.findAll().stream().map(doc -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", doc.getId());
            map.put("name", doc.getUser() != null ? doc.getUser().getName() : "Unknown");
            map.put("specialty", doc.getSpecialty());
            map.put("experience", doc.getExperience());
            map.put("consultationFee", doc.getConsultationFee());
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(doctorsList);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDoctor(@PathVariable Long id) {
        if (doctorRepository.existsById(id)) {
            doctorRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Doctor deleted successfully"));
        }
        return ResponseEntity.notFound().build();
    }
}
