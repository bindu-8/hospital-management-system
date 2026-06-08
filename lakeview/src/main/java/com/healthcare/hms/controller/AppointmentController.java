package com.healthcare.hms.controller;

import com.healthcare.hms.dto.BookAppointmentRequest;
import com.healthcare.hms.model.Appointment;
import com.healthcare.hms.model.Doctor;
import com.healthcare.hms.model.Patient;
import com.healthcare.hms.repository.AppointmentRepository;
import com.healthcare.hms.repository.DoctorRepository;
import com.healthcare.hms.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "*")
public class AppointmentController {

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<Appointment>> getPatientAppointments(@PathVariable Long patientId) {
        // Find patient by user ID since frontend passes logged-in user ID
        Optional<Patient> patientOpt = patientRepository.findByUserId(patientId);
        if (patientOpt.isPresent()) {
            List<Appointment> appointments = appointmentRepository.findByPatientId(patientOpt.get().getId());
            return ResponseEntity.ok(appointments);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<List<Appointment>> getDoctorAppointments(@PathVariable Long doctorId) {
        // Find doctor by user ID since frontend passes logged-in user ID
        Optional<Doctor> doctorOpt = doctorRepository.findByUserId(doctorId);
        if (doctorOpt.isPresent()) {
            List<Appointment> appointments = appointmentRepository.findByDoctorId(doctorOpt.get().getId());
            return ResponseEntity.ok(appointments);
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/book")
    public ResponseEntity<?> bookAppointment(@RequestBody BookAppointmentRequest request) {
        // Note: patientId sent from frontend is the User ID
        Optional<Patient> patientOpt = patientRepository.findByUserId(request.getPatientId());
        Optional<Doctor> doctorOpt = doctorRepository.findById(request.getDoctorId());

        if (patientOpt.isEmpty() || doctorOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid patient or doctor ID"));
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patientOpt.get());
        appointment.setDoctor(doctorOpt.get());
        appointment.setAppointmentDate(LocalDate.parse(request.getDate()));
        appointment.setAppointmentTime(LocalTime.parse(request.getTime()));
        appointment.setStatus("PENDING");
        appointment.setNotes(request.getNotes() != null ? request.getNotes() : "");

        appointmentRepository.save(appointment);

        return ResponseEntity.ok(Map.of("message", "Appointment booked successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAppointment(@PathVariable Long id) {
        if (appointmentRepository.existsById(id)) {
            appointmentRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Appointment deleted successfully"));
        }
        return ResponseEntity.notFound().build();
    }
}
