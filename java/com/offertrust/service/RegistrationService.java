package com.offertrust.service;

import com.offertrust.domain.Organization;
import com.offertrust.domain.User;
import com.offertrust.domain.enums.UserRole;
import com.offertrust.repository.OrganizationRepository;
import com.offertrust.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration with strict role-based access rules:
 *
 * Security rules:
 * 1. Public registration strictly allows CANDIDATE only.
 * 2. HR and COMPANY_ADMIN accounts require an authorized invitation from a registered organization.
 * 3. ADMIN accounts can NEVER be created through public registration or invitations.
 */
@Service
@Transactional
public class RegistrationService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;
    private final InvitationService invitationService;

    public RegistrationService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            PasswordEncoder passwordEncoder,
            InvitationService invitationService) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
        this.invitationService = invitationService;
    }

    /**
     * Public registration: strictly allows CANDIDATE role only.
     */
    public User registerCandidate(String email, String rawPassword, String fullName) {
        return registerUserInternal(email, rawPassword, fullName, UserRole.CANDIDATE, null);
    }

    /**
     * Invited registration: strictly allows HR and COMPANY_ADMIN with a valid invitation token.
     */
    public User registerWithInvitation(String email, String rawPassword, String fullName, String invitationToken) {
        if (invitationToken == null || invitationToken.trim().isEmpty()) {
            throw new SecurityException("An authorized invitation token is required for organization accounts.");
        }

        // Validate and consume token (enforces email matching and expiry)
        InvitationService.Invitation invitation = invitationService.consumeInvitation(
                invitationToken, email, null
        );

        Organization org = organizationRepository.findById(invitation.organizationId())
                .orElseThrow(() -> new IllegalStateException("Organization associated with invitation not found."));

        return registerUserInternal(email, rawPassword, fullName, invitation.role(), org);
    }

    /**
     * General registration entrypoint enforcing security constraints:
     * - CANDIDATE: allowed publicly.
     * - HR and COMPANY_ADMIN: rejected without authorized invitation.
     * - ADMIN: strictly rejected (cannot be created via registration).
     */
    public User registerUser(String email, String rawPassword, String fullName, UserRole role) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
        }

        // Rule 3: ADMIN accounts must NEVER be created through registration
        if (role == UserRole.ADMIN) {
            throw new SecurityException("ADMIN accounts cannot be created through public registration. Platform admins must be provisioned directly by system administrators.");
        }

        // Rule 2: HR and COMPANY_ADMIN require authorized invitations
        if (role == UserRole.HR || role == UserRole.COMPANY_ADMIN) {
            throw new SecurityException("Registration for " + role + " accounts requires an authorized invitation token.");
        }

        // Rule 1: Public registration allows CANDIDATE only
        return registerCandidate(email, rawPassword, fullName);
    }

    private User registerUserInternal(String email, String rawPassword, String fullName, UserRole role, Organization org) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String hashedPassword = passwordEncoder.encode(rawPassword);
        User user = new User(normalizedEmail, hashedPassword, fullName.trim(), role);
        if (org != null) {
            user.setOrganization(org);
        }
        return userRepository.save(user);
    }
}
