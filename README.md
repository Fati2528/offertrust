OfferTrust — Recruitment Offer Verification Platform

About the Project

OfferTrust is a Java-based recruitment offer verification platform designed to help candidates identify potentially fraudulent job offers.

The application uses rule-based risk analysis to examine offer details, detect suspicious indicators, and provide a risk score with recommendations.

Key Features

- Secure Authentication: User registration and login with password encryption.
- Role-Based Access: Separate access for Candidates, HR, Company Admins, and Admins.
- Offer Submission: Candidates can enter job offer details.
- Risk Analysis: Detects suspicious recruiter emails, upfront payment demands, unrealistic salaries, and urgency tactics.
- Risk Classification: Categorizes offers as LOW, MEDIUM, or HIGH risk.
- Offer History: Stores submitted offers for candidates to review.
- Verification Services: Backend support for offer verification and review records.

Technology Stack

- Language: Java
- Backend: Spring Boot
- Frontend: Vaadin Flow
- Database: PostgreSQL / H2 for development and testing
- Security: Spring Security, BCrypt
- Build Tool: Maven
- Deployment Target: Render

How Risk Analysis Works

OfferTrust uses a deterministic, rule-based analysis system.

It checks:

1. Recruiter email domain.
2. Requests for upfront payments or fees.
3. Unusually high compensation.
4. Urgent or pressuring language.
5. Missing offer information.
6. Recruiter and company domain mismatches.

The system generates a risk score between 0 and 100.

Risk Score| Risk Level
0–29| LOW
30–69| MEDIUM
70–100| HIGH

Note: Risk analysis is an advisory tool. It does not guarantee that an offer is genuine or fraudulent. Final verification requires human review.

Run Locally

Prerequisites

- Java 21 or compatible JDK
- Maven 3.9+
- PostgreSQL (if using PostgreSQL configuration)

Steps

1. Clone the repository:
   
   git clone YOUR_GITHUB_REPOSITORY_URL

2. Open the project directory:
   
   cd offertrust

3. Run the application:
   
   mvn spring-boot:run

4. Open your browser:
   
   "http://localhost:8080"

Testing

Run the automated test suite:

mvn clean test

The latest reported test run passed 44 tests covering application startup, domain services, authentication, and rule-based risk analysis.

Project Status

The candidate offer submission and rule-based analysis workflow has been implemented.

Future Improvements

- Complete HR review dashboard.
- Add interactive Admin management features.
- Improve organization verification workflows.
- Complete cloud deployment and production database configuration.

Author

Zara

Disclaimer

OfferTrust is an educational software project developed to demonstrate recruitment offer verification, application security, and rule-based fraud risk detection. It is not a substitute for official background checks or professional verification.
