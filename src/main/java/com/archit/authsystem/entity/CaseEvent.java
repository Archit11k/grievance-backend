package com.archit.authsystem.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(columnList = "caseId,id"))
public class CaseEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long caseId;
    public String trackingId;
    public String action;
    public String actorRole;
    public Long actorId;
    public Long officerId;
    public LocalDateTime createdAt = LocalDateTime.now();
}
