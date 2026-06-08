package com.healthcare.hms.controller;

import com.healthcare.hms.model.Bill;
import com.healthcare.hms.model.Patient;
import com.healthcare.hms.repository.BillRepository;
import com.healthcare.hms.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/bills")
@CrossOrigin(origins = "*")
public class BillController {

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private PatientRepository patientRepository;

    @GetMapping("/patient/{userId}")
    public ResponseEntity<List<Bill>> getPatientBills(@PathVariable Long userId) {
        Optional<Patient> patientOpt = patientRepository.findByUserId(userId);
        if (patientOpt.isPresent()) {
            List<Bill> bills = billRepository.findByPatientId(patientOpt.get().getId());
            return ResponseEntity.ok(bills);
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBillById(@PathVariable Long id) {
        Optional<Bill> billOpt = billRepository.findById(id);
        if (billOpt.isPresent()) {
            Bill bill = billOpt.get();
            // Build a response with patient info since @JsonIgnore hides it
            Patient patient = bill.getPatient();
            String patientName = (patient != null && patient.getUser() != null)
                    ? patient.getUser().getName()
                    : "Unknown";
            return ResponseEntity.ok(Map.of(
                "id", bill.getId(),
                "billDate", bill.getBillDate().toString(),
                "amount", bill.getAmount(),
                "status", bill.getStatus(),
                "description", bill.getDescription() != null ? bill.getDescription() : "",
                "patientName", patientName
            ));
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/create")
    public ResponseEntity<?> createBill(@RequestBody Map<String, Object> request) {
        try {
            System.out.println("Creating bill for request: " + request);
            
            if (request.get("patientId") == null || request.get("amount") == null) {
                return ResponseEntity.badRequest().body(Map.of("message", "Missing required fields: patientId or amount"));
            }

            Long patientId = Long.valueOf(request.get("patientId").toString());
            Double amount = Double.valueOf(request.get("amount").toString());
            String description = request.getOrDefault("description", "").toString();

            Optional<Patient> patientOpt = patientRepository.findById(patientId);
            if (patientOpt.isEmpty()) {
                System.out.println("Patient not found with ID: " + patientId);
                return ResponseEntity.badRequest().body(Map.of("message", "Patient not found"));
            }

            Bill bill = new Bill();
            bill.setPatient(patientOpt.get());
            bill.setAmount(amount);
            bill.setBillDate(LocalDate.now());
            bill.setStatus("UNPAID");
            
            // Truncate description if it's too long for the database column
            if (description.length() > 250) {
                description = description.substring(0, 247) + "...";
            }
            bill.setDescription(description);

            Bill saved = billRepository.save(bill);
            System.out.println("Bill saved with ID: " + saved.getId());

            return ResponseEntity.ok(Map.of(
                "message", "Bill created successfully",
                "billId", saved.getId()
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of(
                "message", "Internal Server Error: " + e.getMessage()
            ));
        }
    }

    @PutMapping("/{id}/pay")
    @jakarta.transaction.Transactional
    public ResponseEntity<?> payBill(@PathVariable Long id) {
        try {
            System.out.println("Processing payment for Bill ID: " + id);
            Optional<Bill> billOpt = billRepository.findById(id);
            
            if (billOpt.isEmpty()) {
                System.out.println("ERROR: Bill not found with ID: " + id);
                return ResponseEntity.status(404).body(Map.of("message", "Bill not found in database"));
            }

            Bill bill = billOpt.get();
            System.out.println("Found Bill. Current status: " + bill.getStatus());
            
            bill.setStatus("PAID");
            Bill updatedBill = billRepository.save(bill);
            billRepository.flush(); // Force immediate database sync

            System.out.println("SUCCESS: Bill ID " + id + " updated to status: " + updatedBill.getStatus());
            return ResponseEntity.ok(Map.of(
                "message", "Payment status updated successfully",
                "billId", id,
                "status", "PAID"
            ));
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR during payment update: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("message", "Internal server error updating payment status"));
        }
    }

    @DeleteMapping("/{id}")
    @jakarta.transaction.Transactional
    public ResponseEntity<?> deleteBill(@PathVariable Long id) {
        try {
            System.out.println("Processing DELETE request for Bill ID: " + id);
            
            Optional<Bill> billOpt = billRepository.findById(id);
            if (billOpt.isEmpty()) {
                System.out.println("DELETE FAILED: Bill ID " + id + " does not exist.");
                return ResponseEntity.status(404).body(Map.of("message", "Bill not found in database"));
            }

            Bill bill = billOpt.get();
            System.out.println("Found Bill for deletion. Current status: " + bill.getStatus());

            // Extra safety: Only allow deleting PAID bills as per requirements
            if (!"PAID".equalsIgnoreCase(bill.getStatus())) {
                System.out.println("DELETE REJECTED: Bill ID " + id + " is not PAID.");
                return ResponseEntity.status(400).body(Map.of("message", "Only paid bills can be deleted."));
            }

            billRepository.delete(bill);
            billRepository.flush(); // Force sync

            System.out.println("DELETE SUCCESSFUL: Bill ID " + id + " removed.");
            return ResponseEntity.ok(Map.of("message", "Bill deleted successfully", "deletedId", id));
        } catch (Exception e) {
            System.err.println("DELETE CRITICAL ERROR: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("message", "Internal server error during deletion"));
        }
    }
}
