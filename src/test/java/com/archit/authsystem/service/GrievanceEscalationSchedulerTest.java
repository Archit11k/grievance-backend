package com.archit.authsystem.service;

import com.archit.authsystem.entity.Grievance;
import com.archit.authsystem.entity.GrievanceStatus;
import com.archit.authsystem.repository.GrievanceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GrievanceEscalationSchedulerTest {

    @Mock
    private GrievanceRepository grievanceRepository;

    @Mock private CaseJournal journal;
    @InjectMocks
    private GrievanceEscalationScheduler scheduler;

    @Test
    void testEscalateOverdueGrievances() {
        Grievance freshGrievance = new Grievance();
        freshGrievance.setStatus(GrievanceStatus.PENDING);
        freshGrievance.setFiledAt(LocalDateTime.now());

        Grievance overdueGrievance = new Grievance();
        overdueGrievance.setStatus(GrievanceStatus.PENDING);
        overdueGrievance.setFiledAt(LocalDateTime.now().minusHours(73));

        Grievance resolvedGrievance = new Grievance();
        resolvedGrievance.setStatus(GrievanceStatus.RESOLVED);
        resolvedGrievance.setFiledAt(LocalDateTime.now().minusHours(80));

        when(grievanceRepository.findOverdueGrievances(eq(List.of(GrievanceStatus.PENDING,
            GrievanceStatus.ASSIGNED, GrievanceStatus.IN_PROGRESS)), any(LocalDateTime.class)))
            .thenReturn(List.of(overdueGrievance));

        scheduler.escalateOverdueGrievances();

        // Fresh should not be updated
        // Overdue should be updated to ESCALATED and saved
        // Resolved should not be updated
        verify(grievanceRepository, times(1)).save(overdueGrievance);
        verify(grievanceRepository, never()).save(freshGrievance);
        verify(grievanceRepository, never()).save(resolvedGrievance);
    }
}
