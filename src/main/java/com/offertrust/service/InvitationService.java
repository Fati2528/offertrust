package com.offertrust.service;

import com.offertrust.domain.enums.UserRole;
import com.offertrust.repository.OrganizationRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing authorized organization invitations.
 *
 * Security rules:
 * 1. CANDIDATE accounts do not require invitations (they register publicly).
 * 2. HR and COMPANY_ADMIN accounts require an authorized invitation token issued by an organization.
 * 3. ADMIN accounts can NEVER be invited or created via invitation tokens.
 */
@Service
public class InvitationService {

    public record Invitation(
            String token,
            String email,
            UserRole role,
            UUID organizationId,
            Instant expiresAt
    ) {
        public boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private final Map<String, Invitation> invitations = new ConcurrentHashMap<>();
    private final OrganizationRepository organizationRepository;

    public InvitationService(OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    /**
     * Creates an authorized invitation for an organization user (HR or COMPANY_ADMIN).
     * ADMIN accounts are strictly rejected.
     */
    public String createInvitation(String email, UserRole role, UUID organizationId) {
        if (role == UserRole.ADMIN) {
            throw new SecurityException("ADMIN accounts cannot be invited via invitation tokens.");
        }
        if (role == UserRole.CANDIDATE) {
            throw new IllegalArgumentException("Candidates do not require an invitation.");
        }
        if (organizationId == null) {
            throw new IllegalArgumentException("Organization ID is required for invitation.");
        }
        if (!organizationRepository.existsById(organizationId)) {
            throw new IllegalArgumentException("Organization not found: " + organizationId);
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Invited email is required.");
        }

        String token = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        invitations.put(token, new Invitation(
                token,
                email.trim().toLowerCase(),
                role,
                organizationId,
                Instant.now().plus(7, ChronoUnit.DAYS)
        ));
        return token;
    }

    /**
     * Validates and consumes an invitation token.
     * Ensures one-time usage and verifies that the recipient email matches.
     */
    public Invitation consumeInvitation(String token, String email, UserRole role) {
        if (token == null || token.trim().isEmpty()) {
            throw new SecurityException("Invitation token is required.");
        }

        String normalizedToken = token.trim();
        Invitation invitation = invitations.get(normalizedToken);
        if (invitation == null) {
            throw new SecurityException("Invalid or non-existent invitation token.");
        }
        if (invitation.isExpired()) {
            invitations.remove(normalizedToken);
            throw new SecurityException("Invitation token has expired.");
        }
        if (email != null && !invitation.email().equalsIgnoreCase(email.trim())) {
            throw new SecurityException("Invitation token was not issued for email: " + email);
        }
        if (role != null && invitation.role() != role) {
            throw new SecurityException("Invitation token is for role " + invitation.role() + ", not " + role);
        }

        // Token consumed (one-time use)
        invitations.remove(normalizedToken);
        return invitation;
    }

    public boolean isValid(String token) {
        if (token == null) return false;
        Invitation inv = invitations.get(token.trim());
        return inv != null && !inv.isExpired();
    }
}
