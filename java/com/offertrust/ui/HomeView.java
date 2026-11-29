package com.offertrust.ui;

import com.offertrust.security.AuthenticatedUser;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

/**
 * Home page visible to all authenticated users.
 * Shows a welcome message and the user's current role.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("OfferTrust — Home")
@PermitAll
public class HomeView extends VerticalLayout {

    public HomeView(AuthenticatedUser authenticatedUser) {
        setSpacing(true);
        setPadding(true);
        setAlignItems(Alignment.CENTER);

        H1 title = new H1("OfferTrust");
        H3 subtitle = new H3("AI-Powered Recruitment Offer Verification Platform");

        Paragraph status = new Paragraph(
            "Phase 3: Spring Security authentication and role-based access control are active."
        );

        // Show personalized greeting
        authenticatedUser.get().ifPresent(user -> {
            Paragraph greeting = new Paragraph(
                "Welcome, " + user.getFullName() + "! Your role: " + user.getRole().name()
            );
            add(greeting);
        });

        Paragraph description = new Paragraph(
            "Use the navigation menu to access your dashboard based on your role."
        );

        addComponentAsFirst(title);
        addComponentAtIndex(1, subtitle);
        addComponentAtIndex(2, status);
        add(description);
    }
}
