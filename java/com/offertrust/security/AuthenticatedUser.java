package com.offertrust.security;

import com.offertrust.domain.User;
import com.offertrust.repository.UserRepository;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Helper component for accessing the currently authenticated user in Vaadin views and services.
 */
@Component
public class AuthenticatedUser {

    private final UserRepository userRepository;
    private final AuthenticationContext authenticationContext;

    public AuthenticatedUser(UserRepository userRepository, AuthenticationContext authenticationContext) {
        this.userRepository = userRepository;
        this.authenticationContext = authenticationContext;
    }

    /**
     * Retrieves the database User entity for the currently authenticated session.
     */
    @Transactional(readOnly = true)
    public Optional<User> get() {
        return authenticationContext.getAuthenticatedUser(CustomUserDetails.class)
                .map(CustomUserDetails::getUser)
                .flatMap(u -> userRepository.findById(u.getId()));
    }

    /**
     * Static helper to get the current username/email from Spring Security context directly.
     */
    public static Optional<String> getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Optional.empty();
        }
        return Optional.ofNullable(auth.getName());
    }

    /**
     * Terminates the session and logs the current user out.
     */
    public void logout() {
        authenticationContext.logout();
    }
}
