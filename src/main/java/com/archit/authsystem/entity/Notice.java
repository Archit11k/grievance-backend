package com.archit.authsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(columnList = "recipient,id"))
public class Notice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @JsonIgnore public Long recipient;
    public Long caseId;
    public String trackingId;
    public String action;
    public LocalDateTime createdAt = LocalDateTime.now();
    public boolean seen;
}
