-- V1: OfferTrust Core Database Schema and Integrity Rules
-- Compliant with PostgreSQL 16+ & H2 (PostgreSQL compatibility mode)

-- 1. Organizations
CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    registration_number VARCHAR(100) NOT NULL UNIQUE,
    domain_name VARCHAR(100) NOT NULL UNIQUE,
    verification_status VARCHAR(30) NOT NULL DEFAULT 'UNVERIFIED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_org_valid_domain CHECK (
        domain_name NOT IN ('gmail.com', 'yahoo.com', 'hotmail.com', 'outlook.com', 'icloud.com')
    ),
    CONSTRAINT chk_org_status CHECK (
        verification_status IN ('UNVERIFIED', 'VERIFIED', 'SUSPENDED')
    )
);

-- 2. Users
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL,
    organization_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_users_organization FOREIGN KEY (organization_id) 
        REFERENCES organizations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_user_role CHECK (
        role IN ('CANDIDATE', 'HR', 'COMPANY_ADMIN', 'ADMIN')
    ),
    CONSTRAINT chk_user_org_consistency CHECK (
        (role IN ('HR', 'COMPANY_ADMIN') AND organization_id IS NOT NULL) OR
        (role IN ('CANDIDATE', 'ADMIN') AND organization_id IS NULL)
    )
);

-- 3. Official Offers (Issued by verified organizations)
CREATE TABLE official_offers (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    issued_by_user_id UUID NOT NULL,
    reference_code VARCHAR(50) NOT NULL UNIQUE,
    candidate_email VARCHAR(150) NOT NULL,
    candidate_name VARCHAR(100) NOT NULL,
    job_title VARCHAR(100) NOT NULL,
    compensation_amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    issue_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_official_offers_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_official_offers_user FOREIGN KEY (issued_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_official_offer_dates CHECK (expiry_date >= issue_date),
    CONSTRAINT chk_official_offer_status CHECK (
        status IN ('ISSUED', 'ACCEPTED', 'DECLINED', 'WITHDRAWN', 'JOINED', 'EXPIRED')
    )
);

-- 4. Candidate Offer Submissions (Unverified claims uploaded by candidates)
CREATE TABLE candidate_offer_submissions (
    id UUID PRIMARY KEY,
    candidate_id UUID NOT NULL,
    claimed_company_name VARCHAR(150) NOT NULL,
    claimed_job_title VARCHAR(100) NOT NULL,
    claimed_compensation NUMERIC(12,2),
    currency VARCHAR(3) DEFAULT 'USD',
    claimed_offer_date DATE,
    document_storage_path VARCHAR(255) NOT NULL,
    document_sha256 VARCHAR(64) NOT NULL,
    latest_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    latest_verification_sequence BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_submissions_candidate FOREIGN KEY (candidate_id) REFERENCES users(id),
    CONSTRAINT uq_submission_candidate UNIQUE (id, candidate_id),
    CONSTRAINT chk_submission_status CHECK (
        latest_status IN ('PENDING', 'VERIFIED_GENUINE', 'REJECTED', 'INCONCLUSIVE')
    )
);

CREATE INDEX idx_submissions_sha256 ON candidate_offer_submissions(document_sha256);

-- 5. Verification Records (Append-only review history with sequence tie-breaker)
CREATE TABLE verification_records (
    id UUID PRIMARY KEY,
    submission_id UUID NOT NULL,
    official_offer_id UUID,
    reviewing_organization_id UUID,
    reviewed_by_user_id UUID NOT NULL,
    review_stage VARCHAR(30) NOT NULL,
    decision VARCHAR(30) NOT NULL,
    reason_and_notes TEXT NOT NULL,
    sequence_number BIGINT GENERATED ALWAYS AS IDENTITY NOT NULL UNIQUE,
    verified_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_verif_submission FOREIGN KEY (submission_id) 
        REFERENCES candidate_offer_submissions(id) ON DELETE RESTRICT,
    CONSTRAINT fk_verif_official_offer FOREIGN KEY (official_offer_id) 
        REFERENCES official_offers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_verif_org FOREIGN KEY (reviewing_organization_id) 
        REFERENCES organizations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_verif_user FOREIGN KEY (reviewed_by_user_id) 
        REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_verif_stage CHECK (
        review_stage IN ('INITIAL_REVIEW', 'RECHECK', 'APPEAL_REVIEW', 'ADMIN_OVERRIDE')
    ),
    CONSTRAINT chk_verif_decision CHECK (
        decision IN ('CONFIRMED_GENUINE', 'REJECTED_COUNTERFEIT', 'REJECTED_ALTERED', 'INCONCLUSIVE')
    ),
    CONSTRAINT chk_verif_stage_org_neutrality CHECK (
        (review_stage IN ('ADMIN_OVERRIDE', 'APPEAL_REVIEW') AND reviewing_organization_id IS NULL) OR
        (review_stage IN ('INITIAL_REVIEW', 'RECHECK') AND reviewing_organization_id IS NOT NULL)
    )
);

CREATE INDEX idx_verif_submission_seq ON verification_records(submission_id, sequence_number DESC);

-- 6. Consent Grants (Granular, purpose-specific, time-bounded permissions)
CREATE TABLE consent_grants (
    id UUID PRIMARY KEY,
    candidate_id UUID NOT NULL,
    submission_id UUID NOT NULL,
    authorized_organization_id UUID NOT NULL,
    scope VARCHAR(50) NOT NULL,
    purpose VARCHAR(255) NOT NULL,
    granted_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT fk_consent_submission_owner FOREIGN KEY (submission_id, candidate_id)
        REFERENCES candidate_offer_submissions(id, candidate_id) ON DELETE RESTRICT,
    CONSTRAINT fk_consent_org FOREIGN KEY (authorized_organization_id)
        REFERENCES organizations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_consent_expiry CHECK (expires_at > granted_at),
    CONSTRAINT chk_consent_scope CHECK (
        scope IN ('CROSS_OFFER_EXISTENCE_ONLY', 'FULL_COMPENSATION', 'COMPLETE_OFFER_DETAILS')
    )
);

CREATE INDEX idx_consent_lookup ON consent_grants(candidate_id, authorized_organization_id, expires_at);
