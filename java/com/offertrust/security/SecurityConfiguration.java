package com.offertrust.security;

import com.vaadin.flow.spring.security.VaadinWebSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Spring Security configuration for OfferTrust, integrated with Vaadin.
 *
 * Key design decisions:
 * 1. Extends VaadinWebSecurity (the official Vaadin + Spring Security integration).
 * 2. Uses BCrypt for password hashing (adaptive, resistant to brute-force).
 * 3. All Vaadin internal resources (VITE, PUSH, etc.) are automatically permitted.
 * 4. The /login route is served by our Vaadin LoginView.
 * 5. The /register route is explicitly public.
 * 6. All other routes require authentication.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration extends VaadinWebSecurity {

    /**
     * BCrypt password encoder - Spring Security standard for secure password hashing.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        // Permit access to the registration page without authentication
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/register").permitAll()
        );

        // Let VaadinWebSecurity handle the rest (Vaadin internal paths, CSRF, etc.)
        super.configure(http);

        // Tell Spring Security our login page is at "/login"
        setLoginView(http, LoginView.class);
    }
}
