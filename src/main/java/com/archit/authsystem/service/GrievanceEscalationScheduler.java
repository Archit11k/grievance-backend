package com.archit.authsystem.service;

import com.archit.authsystem.entity.Grievance;
import com.archit.authsystem.entity.GrievanceStatus;
import com.archit.authsystem.repository.GrievanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class GrievanceEscalationScheduler {

    @Autowired
    private GrievanceRepository grievanceRepository;
    @Autowired
    private CaseJournal journal;

    private static final int SLA_HOURS = 72;

    @org.springframework.transaction.annotation.Transactional
    @Scheduled(fixedRate = 3600000) // runs every hour
    public void escalateOverdueGrievances() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(SLA_HOURS);
        List<Grievance> overdueList = grievanceRepository.findOverdueGrievances(
            List.of(GrievanceStatus.PENDING, GrievanceStatus.ASSIGNED, GrievanceStatus.IN_PROGRESS),
            cutoff
        );
        for (Grievance g : overdueList) {
            g.setStatus(GrievanceStatus.ESCALATED);
            grievanceRepository.save(g);
            journal.record(g, "ESCALATED");
        }
    }
}
