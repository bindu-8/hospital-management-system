package com.healthcare.hms.controller;

import com.healthcare.hms.dto.LoginRequest;
import com.healthcare.hms.dto.RegisterRequest;
import com.healthcare.hms.model.Doctor;
import com.healthcare.hms.model.Patient;
import com.healthcare.hms.model.User;
import com.healthcare.hms.repository.AppointmentRepository;
import com.healthcare.hms.repository.DoctorRepository;
import com.healthcare.hms.repository.PatientRepository;
import com.healthcare.hms.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*") // Allow frontend requests if they were on different ports
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        Optional<User> userOpt = userRepository.findByEmail(request.getEmail());
        
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // In a real app we would use BCryptPasswordEncoder
            if (user.getPassword().equals(request.getPassword()) && user.getRole().equalsIgnoreCase(request.getRole())) {
                Map<String, Object> response = new HashMap<>();
                response.put("message", "Login successful");
                response.put("user_id", user.getId());
                response.put("role", user.getRole());
                response.put("name", user.getName());
                // In a real app we'd return a JWT token here
                response.put("token", "fake-jwt-token-" + user.getId());
                return ResponseEntity.ok(response);
            }
        }
        return ResponseEntity.status(401).body(Map.of("message", "Invalid credentials or role mismatch"));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email already exists"));
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword()); // In a real app, hash this
        user.setRole(request.getRole() != null ? request.getRole().toLowerCase() : "patient");

        user = userRepository.save(user);

        if ("doctor".equalsIgnoreCase(user.getRole())) {
            Doctor doctor = new Doctor();
            doctor.setUser(user);
            doctor.setSpecialty(request.getSpecialty());
            doctor.setExperience(request.getExperience());
            doctorRepository.save(doctor);
        } else if ("patient".equalsIgnoreCase(user.getRole())) {
            Patient patient = new Patient();
            patient.setUser(user);
            patient.setPhone(request.getPhone());
            patient.setGender(request.getGender());
            patient.setBloodGroup(request.getBloodGroup());
            patient.setAddress(request.getAddress());
            
            // Set date of birth from dob field, fallback to age-based calculation
            if (request.getDob() != null && !request.getDob().isEmpty()) {
                patient.setDateOfBirth(LocalDate.parse(request.getDob()));
            } else if (request.getAge() != null && !request.getAge().isEmpty()) {
                int age = Integer.parseInt(request.getAge());
                patient.setDateOfBirth(LocalDate.now().minusYears(age));
            } else {
                patient.setDateOfBirth(LocalDate.of(1990, 1, 1));
            }
            
            patientRepository.save(patient);
        }

        return ResponseEntity.ok(Map.of("message", "Registration successful", "user_id", user.getId()));
    }

    @PostMapping("/reset")
    public ResponseEntity<?> resetDatabase() {
        // Clear child records first to avoid constraint violations
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        
        // Optionally clear users who are NOT admins
        List<User> users = userRepository.findAll();
        for (User user : users) {
            if (!"admin".equalsIgnoreCase(user.getRole())) {
                userRepository.delete(user);
            }
        }
        
        return ResponseEntity.ok(Map.of("message", "Database successfully reset (excluding admins)"));
    }
}
