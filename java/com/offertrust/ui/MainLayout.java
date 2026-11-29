package com.offertrust.ui;

import com.offertrust.security.AuthenticatedUser;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;

/**
 * Main application layout with navigation drawer and logout button.
 * Wraps all authenticated views. Unauthenticated pages (login, register) bypass this layout.
 */
@Layout
public class MainLayout extends AppLayout {

    private final AuthenticatedUser authenticatedUser;

    public MainLayout(AuthenticatedUser authenticatedUser) {
        this.authenticatedUser = authenticatedUser;
        createHeader();
        createDrawer();
    }

    private void createHeader() {
        H1 logo = new H1("OfferTrust");
        logo.getStyle().set("font-size", "var(--lumo-font-size-l)")
                .set("margin", "0");

        // Show logged-in user's name
        Span greeting = new Span();
        authenticatedUser.get().ifPresent(user ->
                greeting.setText("Hello, " + user.getFullName())
        );

        Button logout = new Button("Log out", e -> authenticatedUser.logout());

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), logo, greeting, logout);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(greeting);
        header.setWidthFull();
        header.addClassNames("py-0", "px-m");

        addToNavbar(header);
    }

    private void createDrawer() {
        SideNav nav = new SideNav();

        nav.addItem(new SideNavItem("Home", HomeView.class));
        nav.addItem(new SideNavItem("Candidate Dashboard", CandidateDashboardView.class));
        nav.addItem(new SideNavItem("HR Dashboard", HrDashboardView.class));
        nav.addItem(new SideNavItem("Company Admin", CompanyAdminDashboardView.class));
        nav.addItem(new SideNavItem("Admin Panel", AdminDashboardView.class));

        addToDrawer(nav);
    }
}
