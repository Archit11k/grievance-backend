package com.archit.authsystem.controller;

import com.archit.authsystem.entity.Grievance;
import com.archit.authsystem.service.GrievanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grievances")
@CrossOrigin(origins = "http://localhost:4200")
public class GrievanceController {
    @Autowired
    private GrievanceService grievanceService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public Grievance fileGrievance(
            @RequestBody Grievance grievance,
            @AuthenticationPrincipal UserDetails currentUser) {
        return grievanceService.fileGrievance(currentUser.getUsername(), grievance);
    }

    @GetMapping("/mine")
    @PreAuthorize("isAuthenticated()")
    public List<Grievance> getMyGrievances(
            @AuthenticationPrincipal UserDetails currentUser) {
        return grievanceService.getMyGrievances(currentUser.getUsername());
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUB_ADMIN')")
    public List<Grievance> getAllGrievances(
            @AuthenticationPrincipal UserDetails currentUser) {
        return grievanceService.getAllGrievances(currentUser.getUsername());
    }

    @GetMapping("/assigned")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUB_ADMIN')")
    public List<Grievance> getAssignedGrievances(
            @AuthenticationPrincipal UserDetails currentUser) {
        return grievanceService.getAssignedGrievances(currentUser.getUsername());
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('ADMIN')")
    public Grievance assignGrievance(
            @PathVariable Long id,
            @RequestParam Long officerId) {
        return grievanceService.assignGrievance(id, officerId);
    }

    @PutMapping("/{id}/resolve")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'SUB_ADMIN')")
    public Grievance resolveGrievance(
            @PathVariable Long id,
            @RequestParam String note,
            @AuthenticationPrincipal UserDetails currentUser) {
        return grievanceService.resolveGrievance(id, note, currentUser.getUsername());
    }

    @PutMapping("/{id}/close")
    @PreAuthorize("hasAuthority('ADMIN')")
    public Grievance closeGrievance(@PathVariable Long id) {
        return grievanceService.closeGrievance(id);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('ADMIN')")
    public Map<String, Long> getStats() {
        return grievanceService.getStats();
    }

    @GetMapping("/track/{trackingId}")
    public ResponseEntity<?> trackGrievance(@PathVariable String trackingId) {
        return grievanceService.getByTrackingId(trackingId)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElse(ResponseEntity.status(404).body("No grievance found with this tracking ID"));
    }

    @GetMapping("/department-stats")
    @PreAuthorize("hasAuthority('ADMIN')")
    public Map<String, Object> getDepartmentStats() {
        return grievanceService.getDepartmentStats();
    }
}
