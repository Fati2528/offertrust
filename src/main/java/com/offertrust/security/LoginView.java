package com.offertrust.security;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Vaadin login page integrated with Spring Security form-based authentication.
 *
 * How it works:
 * 1. LoginForm is a built-in Vaadin component that creates a username/password form.
 * 2. It posts the credentials to Spring Security's /login endpoint automatically.
 * 3. If the URL contains "?error", the form shows "Incorrect username or password".
 * 4. The @AnonymousAllowed annotation lets unauthenticated users see this page.
 */
@Route("login")
@PageTitle("Login — OfferTrust")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm loginForm = new LoginForm();

    public LoginView() {
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        // Customize the login form text
        LoginI18n i18n = LoginI18n.createDefault();
        LoginI18n.Form form = i18n.getForm();
        form.setTitle("OfferTrust Login");
        form.setUsername("Email");
        form.setPassword("Password");
        form.setSubmit("Sign In");
        i18n.setForm(form);

        LoginI18n.ErrorMessage errorMessage = i18n.getErrorMessage();
        errorMessage.setTitle("Login Failed");
        errorMessage.setMessage("Incorrect email or password. Please check your credentials and try again.");
        i18n.setErrorMessage(errorMessage);

        loginForm.setI18n(i18n);

        // Post to Spring Security's /login endpoint
        loginForm.setAction("login");

        // Link to registration page
        Anchor registerLink = new Anchor("/register", "Don't have an account? Register here");

        add(loginForm, registerLink);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // If there's an "error" query parameter, show the error message
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            loginForm.setError(true);
        }
    }
}
