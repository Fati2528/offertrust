package com.offertrust.ui;

import com.offertrust.analysis.OfferAnalysisRequest;
import com.offertrust.analysis.OfferRiskAnalysisResult;
import com.offertrust.analysis.RiskLevel;
import com.offertrust.analysis.RuleBasedOfferRiskAnalysisService;
import com.offertrust.domain.CandidateOfferSubmission;
import com.offertrust.domain.User;
import com.offertrust.repository.CandidateOfferSubmissionRepository;
import com.offertrust.security.AuthenticatedUser;
import com.offertrust.util.GroqExplanationService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

/**
 * Candidate Dashboard for OfferTrust.
 *
 * Connected features:
 * 1. Minimal Offer-Entry Form: submits claimed company, job title, compensation, date, and recruiter contact.
 * 2. Rule-Based Offer Risk Analysis: evaluates offer details and displays risk score, level, indicators, and recommendations.
 * 3. Submission History: saves and lists candidate submissions in a data grid.
 */
@Route(value = "candidate", layout = MainLayout.class)
@PageTitle("Candidate Dashboard — OfferTrust")
@RolesAllowed("CANDIDATE")
public class CandidateDashboardView extends VerticalLayout {

    private final AuthenticatedUser authenticatedUser;
    private final CandidateOfferSubmissionRepository submissionRepository;
    private final RuleBasedOfferRiskAnalysisService riskAnalysisService;
    private final GroqExplanationService groqExplanationService;

    private final Grid<CandidateOfferSubmission> historyGrid = new Grid<>(CandidateOfferSubmission.class, false);
    private final VerticalLayout riskResultContainer = new VerticalLayout();

    public CandidateDashboardView(
            AuthenticatedUser authenticatedUser,
            CandidateOfferSubmissionRepository submissionRepository,
            RuleBasedOfferRiskAnalysisService riskAnalysisService,
            GroqExplanationService groqExplanationService
    ) {
        this.authenticatedUser = authenticatedUser;
        this.submissionRepository = submissionRepository;
        this.riskAnalysisService = riskAnalysisService;
        this.groqExplanationService = groqExplanationService;

        setSizeFull();
        setSpacing(true);
        setPadding(true);

        H2 header = new H2("Candidate Dashboard");
        Paragraph description = new Paragraph(
                "Submit your recruitment offer details below. Our deterministic Rule-Based Offer Risk Analysis " +
                "evaluates the offer for common fraud patterns before it is submitted for official verification."
        );

        add(header, description);

        // 1. Create Offer-Entry Form
        FormLayout formLayout = new FormLayout();

        TextField companyField = new TextField("Company Name");
        companyField.setRequiredIndicatorVisible(true);
        companyField.setPlaceholder("e.g. Acme Corporation");

        TextField jobTitleField = new TextField("Job Title");
        jobTitleField.setRequiredIndicatorVisible(true);
        jobTitleField.setPlaceholder("e.g. Junior Software Engineer");

        BigDecimalField compensationField = new BigDecimalField("Offered Compensation ($ USD)");
        compensationField.setPlaceholder("e.g. 85000.00");

        DatePicker offerDateField = new DatePicker("Offer Date");
        offerDateField.setValue(LocalDate.now());

        TextField recruiterEmailField = new TextField("Recruiter Contact Email (Optional)");
        recruiterEmailField.setPlaceholder("e.g. hr@company.com or recruiter@gmail.com");

        TextArea notesField = new TextArea("Contract / Offer Notes (Optional)");
        notesField.setPlaceholder("Paste any special terms, urgency notices, or payment requests from the offer...");
        notesField.setWidthFull();

        formLayout.add(companyField, jobTitleField, compensationField, offerDateField, recruiterEmailField);
        formLayout.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("500px", 2)
        );

        Button submitButton = new Button("Analyze & Submit Offer");
        submitButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        submitButton.addClickListener(event -> {
            if (companyField.isEmpty() || jobTitleField.isEmpty()) {
                Notification.show("Please enter both Company Name and Job Title.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            Optional<User> candidateOpt = authenticatedUser.get();
            if (candidateOpt.isEmpty()) {
                Notification.show("Session expired. Please log in again.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            User candidate = candidateOpt.get();

            // 2. Call Rule-Based Offer Risk Analysis Service
            OfferAnalysisRequest request = new OfferAnalysisRequest(
                    companyField.getValue().trim(),
                    jobTitleField.getValue().trim(),
                    compensationField.getValue() != null ? compensationField.getValue() : BigDecimal.ZERO,
                    "USD",
                    offerDateField.getValue() != null ? offerDateField.getValue() : LocalDate.now(),
                    candidate.getEmail(),
                    recruiterEmailField.getValue() != null ? recruiterEmailField.getValue().trim() : null,
                    notesField.getValue() != null ? notesField.getValue().trim() : null,
                    null
            );

            OfferRiskAnalysisResult riskResult = riskAnalysisService.analyzeOffer(request);

            // 3. Save Submission to Database
            CandidateOfferSubmission submission = new CandidateOfferSubmission();
            submission.setCandidate(candidate);
            submission.setClaimedCompanyName(companyField.getValue().trim());
            submission.setClaimedJobTitle(jobTitleField.getValue().trim());
            submission.setClaimedCompensation(compensationField.getValue());
            submission.setCurrency("USD");
            submission.setClaimedOfferDate(offerDateField.getValue() != null ? offerDateField.getValue() : LocalDate.now());
            submission.setDocumentStoragePath("submissions/" + UUID.randomUUID() + ".pdf");
            submission.setDocumentSha256("sha256-doc-" + UUID.randomUUID().toString().replace("-", ""));

            submissionRepository.save(submission);

            // 4. Display Rule-Based Risk Analysis Result
            displayRiskResult(riskResult);

            // 5. Refresh History Grid
            refreshHistoryGrid();

            Notification.show("Offer submitted successfully! Risk evaluation displayed below.", 4000, Notification.Position.TOP_CENTER)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            // Reset inputs
            companyField.clear();
            jobTitleField.clear();
            compensationField.clear();
            recruiterEmailField.clear();
            notesField.clear();
        });

        VerticalLayout formContainer = new VerticalLayout(new H3("Submit an Offer Letter"), formLayout, notesField, submitButton);
        formContainer.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border", "1px solid var(--lumo-contrast-10pct)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("padding", "var(--lumo-space-m)");

        // 6. Setup History Grid
        historyGrid.addColumn(CandidateOfferSubmission::getClaimedCompanyName).setHeader("Company").setSortable(true);
        historyGrid.addColumn(CandidateOfferSubmission::getClaimedJobTitle).setHeader("Job Title");
        historyGrid.addColumn(s -> s.getClaimedCompensation() != null ? "$" + s.getClaimedCompensation().toPlainString() : "N/A").setHeader("Compensation");
        historyGrid.addColumn(CandidateOfferSubmission::getClaimedOfferDate).setHeader("Offer Date");
        historyGrid.addColumn(CandidateOfferSubmission::getLatestStatus).setHeader("Verification Status");

        VerticalLayout historyContainer = new VerticalLayout(new H3("Your Submission History"), historyGrid);
        historyContainer.setWidthFull();

        add(formContainer, riskResultContainer, historyContainer);

        // Initial grid load
        refreshHistoryGrid();
    }

    private void displayRiskResult(OfferRiskAnalysisResult result) {
        riskResultContainer.removeAll();
        riskResultContainer.setWidthFull();
        riskResultContainer.getStyle()
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("padding", "var(--lumo-space-m)")
                .set("margin-top", "var(--lumo-space-m)");

        String badgeColor = switch (result.riskLevel()) {
            case LOW -> "var(--lumo-success-color)";
            case MEDIUM -> "var(--lumo-warning-color, #e67e22)";
            case HIGH -> "var(--lumo-error-color)";
        };

        String bgColor = switch (result.riskLevel()) {
            case LOW -> "var(--lumo-success-color-10pct)";
            case MEDIUM -> "#fef9e7";
            case HIGH -> "var(--lumo-error-color-10pct)";
        };

        riskResultContainer.getStyle().set("background", bgColor);
        riskResultContainer.getStyle().set("border", "1px solid " + badgeColor);

        H3 title = new H3(result.analysisType() + " — Results");

        Span riskBadge = new Span("Risk Level: " + result.riskLevel() + " (" + result.riskScore() + " / 100)");
        riskBadge.getStyle()
                .set("background", badgeColor)
                .set("color", "#fff")
                .set("font-weight", "bold")
                .set("padding", "4px 12px")
                .set("border-radius", "16px");

        Span evalLabel = new Span("Evaluation: ");
        evalLabel.getStyle().set("font-weight", "bold");
        Paragraph explanation = new Paragraph(evalLabel, new Span(result.explanation()));

        Span recLabel = new Span("Recommendation: ");
        recLabel.getStyle().set("font-weight", "bold");
        Paragraph recommendation = new Paragraph(recLabel, new Span(result.recommendation()));

        // AI-Powered Explanation & Verification Guidance (via Groq with safe fallback)
        String aiExplanationText = groqExplanationService.explain(result);
        VerticalLayout aiContainer = new VerticalLayout();
        aiContainer.setWidthFull();
        aiContainer.getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-left", "4px solid var(--lumo-primary-color)")
                .set("border-radius", "var(--lumo-border-radius-s)")
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)")
                .set("margin-top", "var(--lumo-space-s)");

        Span aiHeader = new Span("🤖 AI Analysis & Verification Guidance");
        aiHeader.getStyle()
                .set("font-weight", "bold")
                .set("color", "var(--lumo-primary-text-color)");

        Paragraph aiContent = new Paragraph(aiExplanationText);
        aiContent.getStyle().set("white-space", "pre-line");
        aiContainer.add(aiHeader, aiContent);

        riskResultContainer.add(new HorizontalLayout(title, riskBadge), explanation, recommendation, aiContainer);

        if (!result.suspiciousIndicators().isEmpty()) {
            H4 indHeader = new H4("Suspicious Indicators Detected (" + result.suspiciousIndicators().size() + "):");
            UnorderedList list = new UnorderedList();
            for (String indicator : result.suspiciousIndicators()) {
                list.add(new ListItem(indicator));
            }
            riskResultContainer.add(indHeader, list);
        }
    }

    private void refreshHistoryGrid() {
        authenticatedUser.get().ifPresent(user -> {
            historyGrid.setItems(submissionRepository.findByCandidateId(user.getId()));
        });
    }
}
