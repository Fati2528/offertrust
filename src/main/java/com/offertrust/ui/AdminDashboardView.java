package com.offertrust.ui;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

/**
 * Dashboard for ADMIN (platform administrator) users only.
 * Admins can manage organizations, conduct appeals, and override verification decisions.
 * Access is restricted by @RolesAllowed — only ADMIN role can enter.
 */
@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Admin Panel — OfferTrust")
@RolesAllowed("ADMIN")
public class AdminDashboardView extends VerticalLayout {

    public AdminDashboardView() {
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Platform Admin Panel");
        Paragraph info = new Paragraph(
            "This is the administration panel. Here you can manage organizations, " +
            "review appeals, conduct admin overrides, and audit the platform. " +
            "Only users with the ADMIN role can access this page."
        );

        Paragraph placeholder = new Paragraph(
            "Admin management tools will be added in later phases."
        );

        add(title, info, placeholder);
    }
}
