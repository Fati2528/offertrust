package com.offertrust.security;

import com.offertrust.domain.Organization;
import com.offertrust.domain.User;
import com.offertrust.domain.enums.OrgVerificationStatus;
import com.offertrust.domain.enums.UserRole;
import com.offertrust.repository.OrganizationRepository;
import com.offertrust.repository.UserRepository;
import com.offertrust.service.InvitationService;
import com.offertrust.service.RegistrationService;
import com.offertrust.ui.AdminDashboardView;
import com.offertrust.ui.CandidateDashboardView;
import com.offertrust.ui.CompanyAdminDashboardView;
import com.offertrust.ui.HrDashboardView;
import jakarta.annotation.security.RolesAllowed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Phase 3 Authentication, Registration, and Role Protection rules:
 *
 * 1. Public registration allows CANDIDATE only.
 * 2. HR and COMPANY_ADMIN require authorized invitations.
 * 3. ADMIN accounts can NEVER be created through public registration.
 * 4. COMPANY_ADMIN dashboard has strict role protection.
 * 5. Password hashing with BCrypt and authentication lifecycle.
 */
@SpringBootTest
@Transactional
class AuthenticationAndRegistrationTests {

    @Autowired private RegistrationService registrationService;
    @Autowired private InvitationService invitationService;
    @Autowired private CustomUserDetailsService userDetailsService;
    @Autowired private UserRepository userRepository;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Organization testOrg;

    @BeforeEach
    void setupOrganization() {
        testOrg = new Organization("Acme Tech", "REG-ACME-999", "acmetech.com");
        testOrg.setVerificationStatus(OrgVerificationStatus.VERIFIED);
        testOrg = organizationRepository.save(testOrg);
    }

    // -------------------------------------------------------------
    // Security Restriction 1: Public registration must allow CANDIDATE only
    // -------------------------------------------------------------

    @Test
    @DisplayName("Public registration successfully creates CANDIDATE account")
    void testPublicRegistrationCreatesCandidateOnly() {
        User candidate = registrationService.registerCandidate(
                "candidate.john@example.com", "SecurePassword123", "John Candidate"
        );

        assertNotNull(candidate.getId());
        assertEquals("candidate.john@example.com", candidate.getEmail());
        assertEquals("John Candidate", candidate.getFullName());
        assertEquals(UserRole.CANDIDATE, candidate.getRole());
        assertTrue(candidate.isActive());
        assertNull(candidate.getOrganization(), "Public candidates do not belong to an organization");
        assertTrue(passwordEncoder.matches("SecurePassword123", candidate.getPasswordHash()));
    }

    // -------------------------------------------------------------
    // Security Restriction 2: HR and COMPANY_ADMIN require authorized invitations
    // -------------------------------------------------------------

    @Test
    @DisplayName("HR registration without authorized invitation is rejected with SecurityException")
    void testHrRegistrationWithoutInvitationThrowsSecurityException() {
        SecurityException ex = assertThrows(SecurityException.class, () ->
                registrationService.registerUser(
                        "hr.uninvited@example.com", "Password123", "Uninvited HR", UserRole.HR
                )
        );
        assertTrue(ex.getMessage().contains("requires an authorized invitation token"));
    }

    @Test
    @DisplayName("COMPANY_ADMIN registration without authorized invitation is rejected with SecurityException")
    void testCompanyAdminRegistrationWithoutInvitationThrowsSecurityException() {
        SecurityException ex = assertThrows(SecurityException.class, () ->
                registrationService.registerUser(
                        "company.admin@example.com", "Password123", "Uninvited Admin", UserRole.COMPANY_ADMIN
                )
        );
        assertTrue(ex.getMessage().contains("requires an authorized invitation token"));
    }

    @Test
    @DisplayName("HR registration with valid authorized invitation succeeds and links to organization")
    void testHrRegistrationWithValidInvitationSucceeds() {
        String token = invitationService.createInvitation(
                "recruiter@acmetech.com", UserRole.HR, testOrg.getId()
        );

        User hrUser = registrationService.registerWithInvitation(
                "recruiter@acmetech.com", "ValidPass123", "Alice Recruiter", token
        );

        assertNotNull(hrUser.getId());
        assertEquals(UserRole.HR, hrUser.getRole());
        assertEquals(testOrg.getId(), hrUser.getOrganization().getId());
        assertEquals("recruiter@acmetech.com", hrUser.getEmail());
        assertTrue(passwordEncoder.matches("ValidPass123", hrUser.getPasswordHash()));
    }

    @Test
    @DisplayName("COMPANY_ADMIN registration with valid authorized invitation succeeds")
    void testCompanyAdminRegistrationWithValidInvitationSucceeds() {
        String token = invitationService.createInvitation(
                "director@acmetech.com", UserRole.COMPANY_ADMIN, testOrg.getId()
        );

        User companyAdmin = registrationService.registerWithInvitation(
                "director@acmetech.com", "DirectorPass123", "David Director", token
        );

        assertNotNull(companyAdmin.getId());
        assertEquals(UserRole.COMPANY_ADMIN, companyAdmin.getRole());
        assertEquals(testOrg.getId(), companyAdmin.getOrganization().getId());
    }

    @Test
    @DisplayName("Registration rejects invalid or expired invitation tokens")
    void testInvalidInvitationTokenRejected() {
        assertThrows(SecurityException.class, () ->
                registrationService.registerWithInvitation(
                        "someone@example.com", "Password123", "Someone", "INV-NONEXISTENT"
                )
        );
    }

    @Test
    @DisplayName("Registration rejects invitation token used with mismatched email")
    void testInvitationEmailMismatchRejected() {
        String token = invitationService.createInvitation(
                "legit@acmetech.com", UserRole.HR, testOrg.getId()
        );

        SecurityException ex = assertThrows(SecurityException.class, () ->
                registrationService.registerWithInvitation(
                        "attacker@example.com", "Password123", "Attacker", token
                )
        );
        assertTrue(ex.getMessage().contains("not issued for email"));
    }

    // -------------------------------------------------------------
    // Security Restriction 3: ADMIN accounts must NEVER be created through registration
    // -------------------------------------------------------------

    @Test
    @DisplayName("Public registration strictly forbids ADMIN account creation")
    void testAdminCannotBeCreatedViaRegistration() {
        SecurityException ex = assertThrows(SecurityException.class, () ->
                registrationService.registerUser(
                        "hacker.admin@example.com", "AdminPassword123", "Fake Admin", UserRole.ADMIN
                )
        );
        assertTrue(ex.getMessage().contains("ADMIN accounts cannot be created through public registration"));
    }

    @Test
    @DisplayName("Invitation system strictly forbids creating ADMIN invitations")
    void testAdminInvitationTokenRejected() {
        SecurityException ex = assertThrows(SecurityException.class, () ->
                invitationService.createInvitation(
                        "admin.wannabe@offertrust.com", UserRole.ADMIN, testOrg.getId()
                )
        );
        assertTrue(ex.getMessage().contains("ADMIN accounts cannot be invited"));
    }

    // -------------------------------------------------------------
    // Security Restriction 4: Dashboard role protections
    // -------------------------------------------------------------

    @Test
    @DisplayName("COMPANY_ADMIN dashboard has strict @RolesAllowed('COMPANY_ADMIN') protection")
    void testCompanyAdminDashboardRoleProtection() {
        RolesAllowed annotation = CompanyAdminDashboardView.class.getAnnotation(RolesAllowed.class);
        assertNotNull(annotation, "CompanyAdminDashboardView must be annotated with @RolesAllowed");
        assertTrue(Arrays.asList(annotation.value()).contains("COMPANY_ADMIN"),
                "CompanyAdminDashboardView must require COMPANY_ADMIN role");
    }

    @Test
    @DisplayName("HR dashboard has strict @RolesAllowed('HR') protection")
    void testHrDashboardRoleProtection() {
        RolesAllowed annotation = HrDashboardView.class.getAnnotation(RolesAllowed.class);
        assertNotNull(annotation, "HrDashboardView must be annotated with @RolesAllowed");
        assertTrue(Arrays.asList(annotation.value()).contains("HR"));
    }

    @Test
    @DisplayName("Candidate dashboard has strict @RolesAllowed('CANDIDATE') protection")
    void testCandidateDashboardRoleProtection() {
        RolesAllowed annotation = CandidateDashboardView.class.getAnnotation(RolesAllowed.class);
        assertNotNull(annotation, "CandidateDashboardView must be annotated with @RolesAllowed");
        assertTrue(Arrays.asList(annotation.value()).contains("CANDIDATE"));
    }

    @Test
    @DisplayName("Admin dashboard has strict @RolesAllowed('ADMIN') protection")
    void testAdminDashboardRoleProtection() {
        RolesAllowed annotation = AdminDashboardView.class.getAnnotation(RolesAllowed.class);
        assertNotNull(annotation, "AdminDashboardView must be annotated with @RolesAllowed");
        assertTrue(Arrays.asList(annotation.value()).contains("ADMIN"));
    }

    // -------------------------------------------------------------
    // Password Hashing and Input Validation
    // -------------------------------------------------------------

    @Test
    @DisplayName("Registration creates user with BCrypt-hashed password, not plaintext")
    void testRegistrationHashesPassword() {
        User user = registrationService.registerCandidate(
                "alice@example.com", "SecurePass123", "Alice Test"
        );

        assertNotNull(user.getId());
        assertEquals("alice@example.com", user.getEmail());
        assertNotEquals("SecurePass123", user.getPasswordHash());
        assertTrue(user.getPasswordHash().startsWith("$2"), "Password should be BCrypt hashed");
        assertTrue(passwordEncoder.matches("SecurePass123", user.getPasswordHash()));
    }

    @Test
    @DisplayName("Duplicate email registration is rejected with clear error message")
    void testDuplicateEmailRejected() {
        registrationService.registerCandidate(
                "bob@example.com", "Password123", "Bob First"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerCandidate(
                        "bob@example.com", "AnotherPass456", "Bob Second"
                )
        );
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    @DisplayName("Password shorter than 8 characters is rejected")
    void testWeakPasswordRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerCandidate(
                        "weak@example.com", "short", "Weak User"
                )
        );
        assertTrue(ex.getMessage().contains("at least 8 characters"));
    }

    @Test
    @DisplayName("Empty full name is rejected")
    void testEmptyNameRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerCandidate(
                        "noname@example.com", "Password123", ""
                )
        );
    }

    @Test
    @DisplayName("Null role in registerUser is rejected")
    void testNullRoleRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                registrationService.registerUser(
                        "norole@example.com", "Password123", "No Role User", null
                )
        );
    }

    // -------------------------------------------------------------
    // Spring Security UserDetails and Authentication lifecycle
    // -------------------------------------------------------------

    @Test
    @DisplayName("UserDetailsService successfully loads a registered user by email")
    void testUserDetailsServiceLoadsRegisteredUser() {
        registrationService.registerCandidate(
                "charlie@example.com", "MyPassword99", "Charlie Auth"
        );

        UserDetails details = userDetailsService.loadUserByUsername("charlie@example.com");

        assertNotNull(details);
        assertEquals("charlie@example.com", details.getUsername());
        assertTrue(passwordEncoder.matches("MyPassword99", details.getPassword()));
        assertTrue(details.isEnabled());
    }

    @Test
    @DisplayName("UserDetailsService throws exception for nonexistent email")
    void testLoadNonexistentUserThrows() {
        assertThrows(UsernameNotFoundException.class, () ->
                userDetailsService.loadUserByUsername("nobody@example.com")
        );
    }

    @Test
    @DisplayName("Deactivated user loads as disabled in Spring Security")
    void testDeactivatedUserIsDisabled() {
        User user = registrationService.registerCandidate(
                "deactivated@example.com", "Password123", "Deactivated User"
        );

        user.setActive(false);
        userRepository.save(user);

        UserDetails details = userDetailsService.loadUserByUsername("deactivated@example.com");
        assertFalse(details.isEnabled(), "Deactivated user must report isEnabled=false");
    }

    @Test
    @DisplayName("UserDetails authorities contain the correct ROLE_ prefix for the user's role")
    void testUserDetailsAuthoritiesMatchRole() {
        // Platform Admins are seeded / created directly in the database
        User admin = new User("sysadmin@offertrust.com", passwordEncoder.encode("AdminPass123"), "System Admin", UserRole.ADMIN);
        userRepository.save(admin);

        UserDetails details = userDetailsService.loadUserByUsername("sysadmin@offertrust.com");

        assertEquals(1, details.getAuthorities().size());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("Email is normalized to lowercase during registration")
    void testEmailNormalizedToLowercase() {
        registrationService.registerCandidate(
                "UpperCase@Example.COM", "Password123", "Upper User"
        );

        UserDetails details = userDetailsService.loadUserByUsername("uppercase@example.com");
        assertEquals("uppercase@example.com", details.getUsername());
    }

    @Test
    @DisplayName("CustomUserDetails exposes user domain properties correctly")
    void testCustomUserDetailsProperties() {
        User saved = registrationService.registerCandidate(
                "props@example.com", "Password123", "Props User"
        );

        UserDetails rawDetails = userDetailsService.loadUserByUsername("props@example.com");
        assertInstanceOf(CustomUserDetails.class, rawDetails);

        CustomUserDetails details = (CustomUserDetails) rawDetails;
        assertEquals("Props User", details.getFullName());
        assertEquals(UserRole.CANDIDATE, details.getRole());
        assertEquals(saved.getId(), details.getId());
        assertNotNull(details.getUser());
    }
}
