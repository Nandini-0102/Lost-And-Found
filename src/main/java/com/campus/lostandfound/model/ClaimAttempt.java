package com.campus.lostandfound.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class ClaimAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    private User claimant;
    @ManyToOne(fetch = FetchType.LAZY)
    private Item item;
    private LocalDateTime attemptTime = LocalDateTime.now();
    private int matchedFeaturesCount;
    @Column(length = 1000)
    private String submittedAnswers;
    @Column(length = 30)
    private String result;
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }
    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }
    public LocalDateTime getAttemptTime() { return attemptTime; }
    public void setAttemptTime(LocalDateTime attemptTime) { this.attemptTime = attemptTime; }
    public int getMatchedFeaturesCount() { return matchedFeaturesCount; }
    public void setMatchedFeaturesCount(int matchedFeaturesCount) { this.matchedFeaturesCount = matchedFeaturesCount; }
    public String getSubmittedAnswers() { return submittedAnswers; }
    public void setSubmittedAnswers(String submittedAnswers) { this.submittedAnswers = submittedAnswers; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
}