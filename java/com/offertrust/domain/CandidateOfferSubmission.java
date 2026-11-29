package com.offertrust.domain;

import com.offertrust.domain.enums.SubmissionStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "candidate_offer_submissions")
public class CandidateOfferSubmission {

    @Id
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private User candidate;

    @NotBlank
    @Column(name = "claimed_company_name", nullable = false, length = 150)
    private String claimedCompanyName;

    @NotBlank
    @Column(name = "claimed_job_title", nullable = false, length = 100)
    private String claimedJobTitle;

    @Column(name = "claimed_compensation", precision = 12, scale = 2)
    private BigDecimal claimedCompensation;

    @Column(length = 3)
    private String currency = "USD";

    @Column(name = "claimed_offer_date")
    private LocalDate claimedOfferDate;

    @NotBlank
    @Column(name = "document_storage_path", nullable = false, length = 255)
    private String documentStoragePath;

    @NotBlank
    @Column(name = "document_sha256", nullable = false, length = 64)
    private String documentSha256;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "latest_status", nullable = false, length = 30)
    private SubmissionStatus latestStatus = SubmissionStatus.PENDING;

    @Column(name = "latest_verification_sequence", nullable = false)
    private long latestVerificationSequence = 0L;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public CandidateOfferSubmission() {
        this.id = UUID.randomUUID();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getCandidate() { return candidate; }
    public void setCandidate(User candidate) { this.candidate = candidate; }

    public String getClaimedCompanyName() { return claimedCompanyName; }
    public void setClaimedCompanyName(String claimedCompanyName) { this.claimedCompanyName = claimedCompanyName; }

    public String getClaimedJobTitle() { return claimedJobTitle; }
    public void setClaimedJobTitle(String claimedJobTitle) { this.claimedJobTitle = claimedJobTitle; }

    public BigDecimal getClaimedCompensation() { return claimedCompensation; }
    public void setClaimedCompensation(BigDecimal claimedCompensation) { this.claimedCompensation = claimedCompensation; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public LocalDate getClaimedOfferDate() { return claimedOfferDate; }
    public void setClaimedOfferDate(LocalDate claimedOfferDate) { this.claimedOfferDate = claimedOfferDate; }

    public String getDocumentStoragePath() { return documentStoragePath; }
    public void setDocumentStoragePath(String documentStoragePath) { this.documentStoragePath = documentStoragePath; }

    public String getDocumentSha256() { return documentSha256; }
    public void setDocumentSha256(String documentSha256) { this.documentSha256 = documentSha256; }

    public SubmissionStatus getLatestStatus() { return latestStatus; }
    public void setLatestStatus(SubmissionStatus latestStatus) { this.latestStatus = latestStatus; }

    public long getLatestVerificationSequence() { return latestVerificationSequence; }
    public void setLatestVerificationSequence(long latestVerificationSequence) { this.latestVerificationSequence = latestVerificationSequence; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
