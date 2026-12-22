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
import java.util.NoSuchElementException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import static com.archit.authsystem.entity.GrievanceStatus.*;

@Service
public class GrievanceService {
    @Autowired
    private GrievanceRepository grievanceRepository;
    @Autowired
    private CaseJournal journal;
    @Autowired
    private UserRepository userRepository;

    @Transactional
    public Grievance fileGrievance(String citizenEmail, Grievance grievance) {
        User citizen = userRepository.findByEmail(citizenEmail)
            .orElseThrow(() -> new NoSuchElementException("User not found"));
        Checks.required(grievance.getTitle(), "Title", 255);
        Checks.length(grievance.getDescription(), "Description", 1000);
        Checks.length(grievance.getCategory(), "Category", 255);
        Checks.length(grievance.getLocation(), "Location", 255);
        Checks.length(grievance.getPriority(), "Priority", 255);
        grievance.setId(null);
        grievance.setAssignedOfficer(null);
        grievance.setResolutionNote(null);
        grievance.setResolvedAt(null);
        grievance.setFiledAt(null);
        grievance.setCitizen(citizen);
        grievance.setStatus(GrievanceStatus.PENDING);
        grievance.setDepartment(mapCategoryToDepartment(grievance.getCategory()));
        grievance.setTrackingId(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        Grievance saved = grievanceRepository.save(grievance);
        journal.record(saved, saved.getStatus().name());
        return saved;
    }

    public List<Grievance> getMyGrievances(String citizenEmail) {
        User citizen = userRepository.findByEmail(citizenEmail)
            .orElseThrow(() -> new NoSuchElementException("User not found"));
        return grievanceRepository.findByCitizen(citizen);
    }

    public List<Grievance> getAllGrievances(String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
            .orElseThrow(() -> new NoSuchElementException("Admin not found"));
        if (admin.getRole() == Role.ADMIN && admin.getDepartment() == null) {
            return grievanceRepository.findAll();
        }
        if (admin.getDepartment() == null) return List.of();
        return grievanceRepository.findByDepartment(admin.getDepartment());
    }

    public List<Grievance> getAssignedGrievances(String officerEmail) {
        User officer = userRepository.findByEmail(officerEmail)
            .orElseThrow(() -> new NoSuchElementException("Officer not found"));
        if (officer.getDepartment() == null && officer.getRole() != Role.ADMIN) return List.of();
        return grievanceRepository.findByAssignedOfficer(officer).stream()
            .filter(g -> officer.getDepartment() == null || officer.getDepartment() == g.getDepartment())
            .toList();
    }

    @Transactional
    public Grievance assignGrievance(Long grievanceId, Long officerId) {
        Grievance grievance = grievanceRepository.findById(grievanceId)
            .orElseThrow(() -> new NoSuchElementException("Grievance not found"));
        User officer = userRepository.findById(officerId)
            .orElseThrow(() -> new NoSuchElementException("Officer not found"));

        requireStatus(grievance, PENDING, ASSIGNED, IN_PROGRESS, ESCALATED);
        if (officer.getRole() != Role.SUB_ADMIN) {
            throw new IllegalArgumentException("Only a sub-admin can be assigned");
        }
        if (officer.getDepartment() == null || grievance.getDepartment() != officer.getDepartment()) {
            throw new IllegalArgumentException("Officer department does not match grievance department");
        }

        grievance.setAssignedOfficer(officer);
        grievance.setStatus(GrievanceStatus.ASSIGNED);
        Grievance saved = grievanceRepository.save(grievance);
        journal.record(saved, saved.getStatus().name());
        return saved;
    }

    private void requireStatus(Grievance grievance, GrievanceStatus... allowed) {
        for (GrievanceStatus status : allowed) {
            if (grievance.getStatus() == status) return;
        }
        throw new IllegalStateException("Invalid transition from " + grievance.getStatus());
    }

    private Grievance workItem(Long id, String email) {
        User actor = userRepository.findByEmail(email)
            .orElseThrow(() -> new AccessDeniedException("Unknown user"));
        Grievance grievance = grievanceRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Grievance not found"));
        if (actor.getRole() == Role.ADMIN) return grievance;
        if (actor.getRole() != Role.SUB_ADMIN || actor.getDepartment() == null
                || actor.getDepartment() != grievance.getDepartment()
                || grievance.getAssignedOfficer() == null
                || !actor.getId().equals(grievance.getAssignedOfficer().getId())) {
            throw new AccessDeniedException("Not assigned to this officer");
        }
        return grievance;
    }

    @Transactional
    public Grievance startGrievance(Long id, String email) {
        Grievance grievance = workItem(id, email);
        requireStatus(grievance, ASSIGNED, ESCALATED);
        if (grievance.getAssignedOfficer() == null) throw new IllegalStateException("Assign an officer first");
        grievance.setStatus(IN_PROGRESS);
        Grievance saved = grievanceRepository.save(grievance);
        journal.record(saved, saved.getStatus().name());
        return saved;
    }

    @Transactional
    public Grievance resolveGrievance(Long id, String note, String officerEmail) {
        Grievance grievance = workItem(id, officerEmail);
        requireStatus(grievance, ASSIGNED, IN_PROGRESS, ESCALATED);
        if (grievance.getAssignedOfficer() == null) throw new IllegalStateException("Assign an officer first");
        Checks.required(note, "Resolution note", 1000);
        grievance.setStatus(GrievanceStatus.RESOLVED);
        grievance.setResolutionNote(note);
        grievance.setResolvedAt(LocalDateTime.now());
        Grievance saved = grievanceRepository.save(grievance);
        journal.record(saved, saved.getStatus().name());
        return saved;
    }

    @Transactional
    public Grievance closeGrievance(Long id) {
        Grievance grievance = grievanceRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Grievance not found"));
        requireStatus(grievance, RESOLVED);
        grievance.setStatus(GrievanceStatus.CLOSED);
        Grievance saved = grievanceRepository.save(grievance);
        journal.record(saved, saved.getStatus().name());
        return saved;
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

    public static Department mapCategoryToDepartment(String category) {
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
