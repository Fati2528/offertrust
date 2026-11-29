package com.offertrust.ui;

import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

/**
 * Dashboard for HR users only.
 * HR users review candidate submissions and issue verification decisions.
 * Access is restricted by @RolesAllowed — only HR role can enter.
 */
@Route(value = "hr", layout = MainLayout.class)
@PageTitle("HR Dashboard — OfferTrust")
@RolesAllowed("HR")
public class HrDashboardView extends VerticalLayout {

    public HrDashboardView() {
        setPadding(true);
        setSpacing(true);

        H2 title = new H2("HR / Recruiter Dashboard");
        Paragraph info = new Paragraph(
            "This is your review dashboard. Here you can review candidate-submitted offers, " +
            "compare them against official offer records, and issue verification decisions. " +
            "Only users with the HR role can access this page."
        );

        Paragraph placeholder = new Paragraph(
            "Verification review workflow will be added in Phase 4."
        );

        add(title, info, placeholder);
    }
}
