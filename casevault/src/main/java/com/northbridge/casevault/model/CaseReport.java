package com.northbridge.casevault.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "case_reports")
public class CaseReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "case_id")
    private IncidentCase incidentCase;

    @ManyToOne(optional = false)
    @JoinColumn(name = "generated_by_id")
    private User generatedBy;

    @Column(nullable = false, updatable = false)
    private Instant generatedAt;

    // The report text is frozen when it is generated: updatable = false and no setter
    @Column(nullable = false, updatable = false, length = 4000)
    private String content;

    @Column(nullable = false)
    private boolean approved;

    @ManyToOne
    @JoinColumn(name = "approved_by_id")
    private User approvedBy;

    private Instant approvedAt;

    protected CaseReport() { }

    public CaseReport(IncidentCase incidentCase, User generatedBy, String content) {
        this.incidentCase = incidentCase;
        this.generatedBy = generatedBy;
        this.content = content;
        this.generatedAt = Instant.now();
        this.approved = false;
    }

    public void approve(User manager) {
        if (approved) {
            throw new IllegalStateException("Already approved");
        }
        this.approved = true;
        this.approvedBy = manager;
        this.approvedAt = Instant.now();
    }

    public Long getId() { return id; }
    public IncidentCase getIncidentCase() { return incidentCase; }
    public User getGeneratedBy() { return generatedBy; }
    public Instant getGeneratedAt() { return generatedAt; }
    public String getContent() { return content; }
    public boolean isApproved() { return approved; }
    public User getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
}