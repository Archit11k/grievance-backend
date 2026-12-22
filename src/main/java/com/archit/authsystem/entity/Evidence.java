package com.archit.authsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(columnList = "caseId"))
public class Evidence {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long caseId;
    public String filename;
    public String mediaType;
    public LocalDateTime createdAt = LocalDateTime.now();
    @JsonIgnore @Lob @Column(length = 5242880)
    public byte[] payload;
}
