package com.careerai.api;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "career_roadmaps")
public class RoadmapRecord {
    @Id
    @Column(length = 320)
    private String ownerEmail;
    @Column(columnDefinition = "text") private String goalsJson;
    @Column(columnDefinition = "text") private String completedJson;
    private Instant updatedAt = Instant.now();

    protected RoadmapRecord() {}
    public RoadmapRecord(String ownerEmail, String goalsJson, String completedJson) {
        this.ownerEmail = ownerEmail; this.goalsJson = goalsJson; this.completedJson = completedJson;
    }
    public String getOwnerEmail() { return ownerEmail; }
    public String getGoalsJson() { return goalsJson; }
    public String getCompletedJson() { return completedJson; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String goalsJson, String completedJson) {
        this.goalsJson = goalsJson; this.completedJson = completedJson; this.updatedAt = Instant.now();
    }
}
