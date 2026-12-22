package com.archit.authsystem.service;

import com.archit.authsystem.entity.*;
import com.archit.authsystem.repository.GrievanceRepository;
import com.archit.authsystem.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GrievanceServiceTest {

    @Mock
    private GrievanceRepository grievanceRepository;

    @Mock
    private UserRepository userRepository;

    @Mock private CaseJournal journal;
    @InjectMocks
    private GrievanceService grievanceService;

    private User citizen;
    private User waterOfficer;
    private User electricityOfficer;

    @BeforeEach
    void setUp() {
        citizen = new User();
        citizen.setId(1L);
        citizen.setEmail("citizen@example.com");
        citizen.setRole(Role.USER);

        waterOfficer = new User();
        waterOfficer.setId(2L);
        waterOfficer.setEmail("water@example.com");
        waterOfficer.setRole(Role.SUB_ADMIN);
        waterOfficer.setDepartment(Department.WATER_RESOURCES);

        electricityOfficer = new User();
        electricityOfficer.setId(3L);
        electricityOfficer.setEmail("electricity@example.com");
        electricityOfficer.setRole(Role.SUB_ADMIN);
        electricityOfficer.setDepartment(Department.ELECTRICITY);
    }

    @Test
    void testFileGrievance_MapsCategoryAndGeneratesTrackingId() {
        Grievance grievance = new Grievance();
        grievance.setTitle("Leak in pipe");
        grievance.setCategory("Water Supply");

        when(userRepository.findByEmail(citizen.getEmail())).thenReturn(Optional.of(citizen));
        when(grievanceRepository.save(any(Grievance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Grievance saved = grievanceService.fileGrievance(citizen.getEmail(), grievance);

        assertNotNull(saved);
        assertEquals(Department.WATER_RESOURCES, saved.getDepartment());
        assertNotNull(saved.getTrackingId());
        assertEquals(8, saved.getTrackingId().length());
        assertEquals(GrievanceStatus.PENDING, saved.getStatus());
        assertEquals(citizen, saved.getCitizen());
    }

    @Test
    void testAssignGrievance_ValidDepartmentMatch() {
        Grievance grievance = new Grievance();
        grievance.setId(10L);
        grievance.setStatus(GrievanceStatus.PENDING);
        grievance.setDepartment(Department.WATER_RESOURCES);

        when(grievanceRepository.findById(10L)).thenReturn(Optional.of(grievance));
        when(userRepository.findById(2L)).thenReturn(Optional.of(waterOfficer));
        when(grievanceRepository.save(any(Grievance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Grievance assigned = grievanceService.assignGrievance(10L, 2L);

        assertEquals(waterOfficer, assigned.getAssignedOfficer());
        assertEquals(GrievanceStatus.ASSIGNED, assigned.getStatus());
    }

    @Test
    void testAssignGrievance_ThrowsExceptionOnDepartmentMismatch() {
        Grievance grievance = new Grievance();
        grievance.setId(10L);
        grievance.setStatus(GrievanceStatus.PENDING);
        grievance.setDepartment(Department.WATER_RESOURCES);

        when(grievanceRepository.findById(10L)).thenReturn(Optional.of(grievance));
        when(userRepository.findById(3L)).thenReturn(Optional.of(electricityOfficer));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            grievanceService.assignGrievance(10L, 3L);
        });

        assertEquals("Officer department does not match grievance department", exception.getMessage());
        verify(grievanceRepository, never()).save(any(Grievance.class));
    }
}
