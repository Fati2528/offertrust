package com.offertrust.ui;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

/**
 * Dashboard for COMPANY_ADMIN users only.
 * Company Administrators manage their organization profile, issue official offers,
 * and invite HR recruiters to the platform.
 *
 * Access is restricted by @RolesAllowed("COMPANY_ADMIN") — Spring Security enforces this strictly.
 */
@Route(value = "company-admin", layout = MainLayout.class)
@PageTitle("Company Admin Dashboard — OfferTrust")
@RolesAllowed("COMPANY_ADMIN")
public class CompanyAdminDashboardView extends VerticalLayout {

    public CompanyAdminDashboardView() {
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("Company Administrator Dashboard");
        Paragraph info = new Paragraph(
                "Welcome to the Employer Management Portal. As a Company Administrator, you can:"
        );

        Paragraph features = new Paragraph(
                "• Manage company profile and registration details\n" +
                "• Issue authorized invitations for HR recruiters\n" +
                "• Register and manage official offers issued by your organization\n" +
                "• Review verification audit history for your company"
        );
        features.getStyle().set("white-space", "pre-line");

        Paragraph placeholder = new Paragraph(
                "Full organization management tools will be connected in Phase 4."
        );

        add(title, info, features, placeholder);
    }
}
