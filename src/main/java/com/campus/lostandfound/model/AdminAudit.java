package com.campus.lostandfound.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class AdminAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 10)
    private String actorRollNumber;
    @Column(nullable = false, length = 80)
    private String action;
    @Column(length = 1000)
    private String details;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getActorRollNumber() { return actorRollNumber; }
    public void setActorRollNumber(String actorRollNumber) { this.actorRollNumber = actorRollNumber; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
