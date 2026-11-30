package com.offertrust.domain;

import com.offertrust.domain.enums.ConsentScope;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consent_grants")
public class ConsentGrant {

    @Id
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private User candidate;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private CandidateOfferSubmission submission;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "authorized_organization_id", nullable = false)
    private Organization authorizedOrganization;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ConsentScope scope;

    @NotBlank
    @Column(nullable = false, length = 255)
    private String purpose;

    @NotNull
    @Column(name = "granted_at", nullable = false, updatable = false)
    private Instant grantedAt = Instant.now();

    @NotNull
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    public ConsentGrant() {
        this.id = UUID.randomUUID();
    }

    public boolean isCurrentlyActive() {
        return revokedAt == null && Instant.now().isBefore(expiresAt);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getCandidate() { return candidate; }
    public void setCandidate(User candidate) { this.candidate = candidate; }

    public CandidateOfferSubmission getSubmission() { return submission; }
    public void setSubmission(CandidateOfferSubmission submission) { this.submission = submission; }

    public Organization getAuthorizedOrganization() { return authorizedOrganization; }
    public void setAuthorizedOrganization(Organization authorizedOrganization) { this.authorizedOrganization = authorizedOrganization; }

    public ConsentScope getScope() { return scope; }
    public void setScope(ConsentScope scope) { this.scope = scope; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public Instant getGrantedAt() { return grantedAt; }
    public void setGrantedAt(Instant grantedAt) { this.grantedAt = grantedAt; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
}
