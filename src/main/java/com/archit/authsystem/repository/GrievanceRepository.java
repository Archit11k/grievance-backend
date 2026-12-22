package com.archit.authsystem.repository;

import com.archit.authsystem.entity.Department;
import com.archit.authsystem.entity.Grievance;
import com.archit.authsystem.entity.GrievanceStatus;
import com.archit.authsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

public interface GrievanceRepository extends JpaRepository<Grievance, Long> {
    List<Grievance> findByCitizen(User citizen);
    List<Grievance> findByAssignedOfficer(User officer);
    List<Grievance> findByStatus(GrievanceStatus status);
    Long countByStatus(GrievanceStatus status);
    List<Grievance> findByDepartment(Department department);
    long countByDepartmentAndStatus(Department department, GrievanceStatus status);
    Optional<Grievance> findByTrackingId(String trackingId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Grievance> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM Grievance g WHERE g.status IN :statuses AND g.filedAt < :cutoff")
    List<Grievance> findOverdueGrievances(
        @Param("statuses") List<GrievanceStatus> statuses,
        @Param("cutoff") LocalDateTime cutoff
    );
}
