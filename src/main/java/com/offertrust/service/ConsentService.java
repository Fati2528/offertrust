package com.offertrust.service;

import com.offertrust.domain.ConsentGrant;
import com.offertrust.domain.enums.ConsentScope;
import com.offertrust.repository.ConsentGrantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Service managing purpose-specific, time-bounded candidate consent and revocation.
 */
@Service
@Transactional
public class ConsentService {

    private final ConsentGrantRepository consentGrantRepository;

    public ConsentService(ConsentGrantRepository consentGrantRepository) {
        this.consentGrantRepository = consentGrantRepository;
    }

    /**
     * Checks whether an organization is actively authorized to view candidate data.
     * Guaranteed to return false once revokedAt is set or expiresAt has passed.
     */
    @Transactional(readOnly = true)
    public boolean hasActiveConsent(UUID submissionId, UUID organizationId, ConsentScope requiredScope) {
        Optional<ConsentGrant> grantOpt = consentGrantRepository.findActiveGrant(
                submissionId, organizationId, Instant.now()
        );

        if (grantOpt.isEmpty()) {
            return false;
        }

        ConsentGrant grant = grantOpt.get();
        // Scope hierarchy: COMPLETE_OFFER_DETAILS covers all scopes
        if (grant.getScope() == ConsentScope.COMPLETE_OFFER_DETAILS) {
            return true;
        }

        return grant.getScope() == requiredScope;
    }

    /**
     * Revokes consent immediately, cutting off all future access.
     */
    public void revokeConsent(UUID consentId, UUID candidateId) {
        ConsentGrant grant = consentGrantRepository.findById(consentId)
                .orElseThrow(() -> new IllegalArgumentException("Consent grant not found: " + consentId));

        if (!grant.getCandidate().getId().equals(candidateId)) {
            throw new SecurityException("Candidate may only revoke their own consent grants.");
        }

        grant.setRevokedAt(Instant.now());
        consentGrantRepository.save(grant);
    }
}
