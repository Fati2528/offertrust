package com.offertrust.security;

import com.offertrust.domain.User;
import com.offertrust.service.RegistrationService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Registration page for OfferTrust.
 *
 * Security rules:
 * 1. Public registration creates CANDIDATE accounts only.
 * 2. HR and COMPANY_ADMIN accounts require an authorized invitation code.
 * 3. ADMIN accounts can never be created through registration.
 */
@Route("register")
@PageTitle("Register — OfferTrust")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    public RegisterView(RegistrationService registrationService) {
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setMaxWidth("420px");
        getStyle().set("margin", "0 auto");

        H2 title = new H2("Create Your Account");
        Paragraph subtitle = new Paragraph("Public registration creates a Candidate account. " +
                "Invited HR and Company Admins may enter an authorized invitation code.");
        subtitle.getStyle().set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("text-align", "center");

        EmailField emailField = new EmailField("Email");
        emailField.setWidthFull();
        emailField.setRequiredIndicatorVisible(true);
        emailField.setErrorMessage("Please enter a valid email address");

        PasswordField passwordField = new PasswordField("Password");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);
        passwordField.setMinLength(8);
        passwordField.setHelperText("Minimum 8 characters");
		PasswordField confirmPasswordField = new PasswordField("Confirm Password");
confirmPasswordField.setWidthFull();
confirmPasswordField.setRequiredIndicatorVisible(true);

TextField fullNameField = new TextField("Full Name");
fullNameField.setWidthFull();
fullNameField.setRequiredIndicatorVisible(true);
        TextField invitationCodeField = new TextField("Invitation Code (Optional)");
        invitationCodeField.setWidthFull();
        invitationCodeField.setPlaceholder("e.g. INV-12345678");
        invitationCodeField.setHelperText("Leave blank for Candidate. Required for HR or Company Admin.");

        Button registerButton = new Button("Register");
        registerButton.setWidthFull();
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        registerButton.addClickListener(event -> {
    System.out.println("REGISTER BUTTON EVENT RECEIVED");
    Notification.show("Register button clicked!");
	
            // Client-side checks
            if (emailField.isEmpty() || passwordField.isEmpty() || fullNameField.isEmpty()) {
                Notification.show("Please fill in all required fields.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            if (!passwordField.getValue().equals(confirmPasswordField.getValue())) {
                Notification.show("Passwords do not match.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            try {
                String inviteCode = invitationCodeField.getValue() != null ? invitationCodeField.getValue().trim() : "";
                User registered;

                if (inviteCode.isEmpty()) {
                    // Rule 1: Public registration creates CANDIDATE only
                    registered = registrationService.registerCandidate(
                            emailField.getValue(),
                            passwordField.getValue(),
                            fullNameField.getValue()
                    );
                } else {
                    // Rule 2: HR / COMPANY_ADMIN require valid invitation
                    registered = registrationService.registerWithInvitation(
                            emailField.getValue(),
                            passwordField.getValue(),
                            fullNameField.getValue(),
                            inviteCode
                    );
                }

                Notification.show("Registration successful (" + registered.getRole() + ")! Please log in.", 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

                // Redirect to login page
                getUI().ifPresent(ui -> ui.navigate("login"));

            } catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
                Notification.show(e.getMessage(), 5000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        Anchor loginLink = new Anchor("login", "Already have an account? Sign in");

        add(title, subtitle, emailField, passwordField, confirmPasswordField, fullNameField, invitationCodeField, registerButton, loginLink);
    }
}

