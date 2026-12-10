package com.careerai.api;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resume_analyses")
public class ResumeAnalysisRecord {
    @Id
    private UUID id = UUID.randomUUID();
    @Column(nullable = false, length = 320)
    private String ownerEmail;
    @Column(nullable = false)
    private String filename;
    private int score;
    @Column(columnDefinition = "text") private String skillsJson;
    @Column(columnDefinition = "text") private String missingJson;
    @Column(columnDefinition = "text") private String rolesJson;
    @Column(columnDefinition = "text") private String issuesJson;
    @Column(columnDefinition = "text") private String draft;
    private Instant createdAt = Instant.now();

    protected ResumeAnalysisRecord() {}
    public ResumeAnalysisRecord(String ownerEmail, String filename, int score, String skillsJson, String missingJson, String rolesJson, String issuesJson, String draft) {
        this.ownerEmail = ownerEmail; this.filename = filename; this.score = score;
        this.skillsJson = skillsJson; this.missingJson = missingJson; this.rolesJson = rolesJson;
        this.issuesJson = issuesJson; this.draft = draft;
    }
    public UUID getId() { return id; }
    public String getOwnerEmail() { return ownerEmail; }
    public String getFilename() { return filename; }
    public int getScore() { return score; }
    public String getSkillsJson() { return skillsJson; }
    public String getMissingJson() { return missingJson; }
    public String getRolesJson() { return rolesJson; }
    public String getIssuesJson() { return issuesJson; }
    public String getDraft() { return draft; }
    public Instant getCreatedAt() { return createdAt; }
    public void updateDraft(String draft) { this.draft = draft; }
}
