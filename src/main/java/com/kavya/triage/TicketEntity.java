package com.kavya.triage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tickets")
public class TicketEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    private String customerName;
    private String module;

    @Column(nullable = false)
    private String status;

    private String triageCategory;
    private String triagePriority;
    @Column(length = 2000)
    private String triageNextAction;
    private String triageSource;

    public TicketEntity() {}

    public TicketEntity(String title, String description, String customerName, String module, String status) {
        this.title = title;
        this.description = description;
        this.customerName = customerName;
        this.module = module;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCustomerName() { return customerName; }
    public String getModule() { return module; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTriageCategory() { return triageCategory; }
    public String getTriagePriority() { return triagePriority; }
    public String getTriageNextAction() { return triageNextAction; }
    public String getTriageSource() { return triageSource; }

    public void applyTriage(TriageService.TriageResult result) {
        this.triageCategory = result.category();
        this.triagePriority = result.priority();
        this.triageNextAction = result.suggestedAction();
        this.triageSource = result.source();
        this.status = "TRIAGED";
    }
}
