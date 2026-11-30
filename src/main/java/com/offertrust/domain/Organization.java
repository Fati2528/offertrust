package com.offertrust.domain;

import com.offertrust.domain.enums.OrgVerificationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "organizations")
public class Organization {

    @Id
    private UUID id;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String name;

    @NotBlank
    @Column(name = "registration_number", nullable = false, unique = true, length = 100)
    private String registrationNumber;

    @NotBlank
    @Column(name = "domain_name", nullable = false, unique = true, length = 100)
    private String domainName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private OrgVerificationStatus verificationStatus = OrgVerificationStatus.UNVERIFIED;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Organization() {
        this.id = UUID.randomUUID();
    }

    public Organization(String name, String registrationNumber, String domainName) {
        this();
        this.name = name;
        this.registrationNumber = registrationNumber;
        this.domainName = domainName;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public OrgVerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(OrgVerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
