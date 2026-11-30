OfferTrust — AI-Powered Job Offer Verification Platform

OfferTrust is a web-based platform designed to help candidates evaluate job offers and identify potentially suspicious or misleading employment opportunities.

The project combines job-offer verification, user authentication, and AI-powered explanations to support more informed career decisions.

Key Features

- User Authentication: Registration and login functionality using Spring Security.
- Role-Based Access: Separate access for Candidates, HR, and Company Administrators.
- Job Offer Verification: Designed to help users assess the credibility of employment offers.
- AI Integration: Uses the Groq API to generate AI-powered explanations and insights related to job offers.
- Candidate Dashboard: Provides candidates with access to relevant platform features.
- Database Integration: Uses Spring Data JPA and H2 database for data persistence during development.

AI Integration

OfferTrust integrates the Groq API to bring AI-powered explanations into the platform.

The AI integration is intended to:

- Generate understandable explanations.
- Help users interpret job and offer-related information.
- Make technical information easier for candidates to understand.

AI-generated responses should be treated as guidance, not as a guarantee that a job offer is genuine.

Technology Stack

Technology| Purpose
Java 21| Backend development
Spring Boot 3.4.3| Application framework
Vaadin 24.6.5| User interface
Spring Security| Authentication and authorization
Spring Data JPA| Database operations
H2 Database| Development database
Groq API| AI-powered explanations
Maven| Build and dependency management

Project Structure

OfferTrust/
├── src/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   └── test/
├── pom.xml
└── README.md

Getting Started

Prerequisites

- Java 21 or compatible configured JDK
- Maven
- Groq API key for AI functionality

Run Locally

1. Clone the repository:

git clone https://github.com/Fati2528/OfferTrust.git

2. Navigate into the project:

cd OfferTrust

3. Configure your Groq API key as an environment variable:

GROQ_API_KEY=your_api_key

Do not commit API keys or other secrets to GitHub.

4. Run the application:

mvn spring-boot:run

5. Open:

http://localhost:8080

Future Improvements

- Complete registration and account-management flow.
- Improve accessibility and keyboard navigation.
- Strengthen security testing and authorization checks.
- Optimize database queries and application performance.
- Expand AI-powered job-offer analysis.
- Add comprehensive automated tests.

Project Status

OfferTrust is an academic software development project under active improvement. Some features and user flows still require further testing and refinement.
