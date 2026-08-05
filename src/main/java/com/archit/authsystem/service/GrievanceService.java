package com.archit.authsystem.service;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.repository.GrievanceRepository;
import com.archit.authsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class GrievanceService {
    @Autowired
    private GrievanceRepository grievanceRepository;
    @Autowired
    private UserRepository userRepository;

    public Grievance fileGrievance(String citizenEmail, Grievance grievance) {
        User citizen = userRepository.findByEmail(citizenEmail)
            .orElseThrow(() -> new RuntimeException("User not found"));
        grievance.setCitizen(citizen);
        grievance.setStatus(GrievanceStatus.PENDING);
        grievance.setDepartment(mapCategoryToDepartment(grievance.getCategory()));
        grievance.setTrackingId(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        return grievanceRepository.save(grievance);
    }

    public List<Grievance> getMyGrievances(String citizenEmail) {
        User citizen = userRepository.findByEmail(citizenEmail)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return grievanceRepository.findByCitizen(citizen);
    }

    public List<Grievance> getAllGrievances(String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
            .orElseThrow(() -> new RuntimeException("Admin not found"));
        if (admin.getDepartment() == null) {
            return grievanceRepository.findAll();
        }
        return grievanceRepository.findByDepartment(admin.getDepartment());
    }

    public List<Grievance> getAssignedGrievances(String officerEmail) {
        User officer = userRepository.findByEmail(officerEmail)
            .orElseThrow(() -> new RuntimeException("Officer not found"));
        return grievanceRepository.findByAssignedOfficer(officer);
    }

    public Grievance assignGrievance(Long grievanceId, Long officerId) {
        Grievance grievance = grievanceRepository.findById(grievanceId)
            .orElseThrow(() -> new RuntimeException("Grievance not found"));
        User officer = userRepository.findById(officerId)
            .orElseThrow(() -> new RuntimeException("Officer not found"));

        // Validate department match
        if (grievance.getDepartment() != null && officer.getDepartment() != null
                && grievance.getDepartment() != officer.getDepartment()) {
            throw new RuntimeException("Officer department does not match grievance department");
        }

        grievance.setAssignedOfficer(officer);
        grievance.setStatus(GrievanceStatus.ASSIGNED);
        return grievanceRepository.save(grievance);
    }

    public Grievance resolveGrievance(Long id, String note, String officerEmail) {
        Grievance grievance = grievanceRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Grievance not found"));
        grievance.setStatus(GrievanceStatus.RESOLVED);
        grievance.setResolutionNote(note);
        grievance.setResolvedAt(LocalDateTime.now());
        return grievanceRepository.save(grievance);
    }

    public Grievance closeGrievance(Long id) {
        Grievance grievance = grievanceRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Grievance not found"));
        grievance.setStatus(GrievanceStatus.CLOSED);
        return grievanceRepository.save(grievance);
    }

    public Map<String, Long> getStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("pending", grievanceRepository.countByStatus(GrievanceStatus.PENDING));
        stats.put("assigned", grievanceRepository.countByStatus(GrievanceStatus.ASSIGNED));
        stats.put("inProgress", grievanceRepository.countByStatus(GrievanceStatus.IN_PROGRESS));
        stats.put("resolved", grievanceRepository.countByStatus(GrievanceStatus.RESOLVED));
        stats.put("closed", grievanceRepository.countByStatus(GrievanceStatus.CLOSED));
        stats.put("escalated", grievanceRepository.countByStatus(GrievanceStatus.ESCALATED));
        return stats;
    }

    public Optional<Grievance> getByTrackingId(String trackingId) {
        return grievanceRepository.findByTrackingId(trackingId);
    }

    public Map<String, Object> getDepartmentStats() {
        Map<String, Object> result = new HashMap<>();
        for (Department d : Department.values()) {
            Map<String, Long> counts = new HashMap<>();
            for (GrievanceStatus s : GrievanceStatus.values()) {
                counts.put(s.name(), grievanceRepository.countByDepartmentAndStatus(d, s));
            }
            result.put(d.name(), counts);
        }
        return result;
    }

    private Department mapCategoryToDepartment(String category) {
        if (category == null) return Department.GENERAL_ADMINISTRATION;
        return switch (category) {
            case "Roads and Infrastructure" -> Department.PUBLIC_WORKS;
            case "Water Supply" -> Department.WATER_RESOURCES;
            case "Electricity" -> Department.ELECTRICITY;
            case "Sanitation" -> Department.SANITATION;
            case "Public Safety" -> Department.PUBLIC_SAFETY;
            default -> Department.GENERAL_ADMINISTRATION;
        };
    }
}
