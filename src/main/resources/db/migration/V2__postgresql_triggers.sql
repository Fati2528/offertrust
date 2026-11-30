-- V2: PostgreSQL triggers for validation and append-only immutability
-- Note: Only executed in PostgreSQL environments

CREATE OR REPLACE FUNCTION validate_verification_reviewer()
RETURNS TRIGGER AS $$
DECLARE
    v_user_role VARCHAR(30);
    v_user_org_id UUID;
    v_user_active BOOLEAN;
    v_org_status VARCHAR(30);
    v_offer_org_id UUID;
    v_offer_candidate_email VARCHAR(150);
    v_submission_candidate_email VARCHAR(150);
    v_submission_claimed_company VARCHAR(150);
    v_offer_org_name VARCHAR(150);
BEGIN
    NEW.verified_at := CURRENT_TIMESTAMP;

    -- 1. Reviewer identity, role, and active status
    SELECT role, organization_id, active 
    INTO v_user_role, v_user_org_id, v_user_active
    FROM users
    WHERE id = NEW.reviewed_by_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Reviewer user ID % does not exist.', NEW.reviewed_by_user_id;
    END IF;

    IF v_user_active IS NOT TRUE THEN
        RAISE EXCEPTION 'User % is deactivated and cannot create verification records.', NEW.reviewed_by_user_id;
    END IF;

    -- 2. Review stage vs reviewer role and organization
    IF NEW.review_stage IN ('ADMIN_OVERRIDE', 'APPEAL_REVIEW') THEN
        IF v_user_role != 'ADMIN' THEN
            RAISE EXCEPTION 'User % with role % is unauthorized for stage %.', 
                NEW.reviewed_by_user_id, v_user_role, NEW.review_stage;
        END IF;
    ELSE
        IF v_user_role != 'HR' THEN
            RAISE EXCEPTION 'User % with role % is unauthorized to conduct company verification. Only active HR role is permitted.', 
                NEW.reviewed_by_user_id, v_user_role;
        END IF;

        IF v_user_org_id != NEW.reviewing_organization_id THEN
            RAISE EXCEPTION 'HR user belongs to organization %, not reviewing organization %.', 
                v_user_org_id, NEW.reviewing_organization_id;
        END IF;

        SELECT verification_status INTO v_org_status
        FROM organizations
        WHERE id = NEW.reviewing_organization_id;

        IF v_org_status != 'VERIFIED' THEN
            RAISE EXCEPTION 'Organization % is %; unverified organizations cannot issue verification decisions.', 
                NEW.reviewing_organization_id, v_org_status;
        END IF;
    END IF;

    -- 3. Official offer consistency checks (including claimed company check for all reviews)
    IF NEW.official_offer_id IS NOT NULL THEN
        SELECT o.organization_id, o.candidate_email, org.name 
        INTO v_offer_org_id, v_offer_candidate_email, v_offer_org_name
        FROM official_offers o
        JOIN organizations org ON o.organization_id = org.id
        WHERE o.id = NEW.official_offer_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Linked official offer ID % does not exist.', NEW.official_offer_id;
        END IF;

        IF NEW.reviewing_organization_id IS NOT NULL AND v_offer_org_id != NEW.reviewing_organization_id THEN
            RAISE EXCEPTION 'Official offer % belongs to organization %, not reviewing organization %.', 
                NEW.official_offer_id, v_offer_org_id, NEW.reviewing_organization_id;
        END IF;

        SELECT u.email, s.claimed_company_name 
        INTO v_submission_candidate_email, v_submission_claimed_company
        FROM candidate_offer_submissions s
        JOIN users u ON s.candidate_id = u.id
        WHERE s.id = NEW.submission_id;

        IF LOWER(v_offer_candidate_email) != LOWER(v_submission_candidate_email) THEN
            RAISE EXCEPTION 'Official offer recipient (%) does not match submitting candidate (%).', 
                v_offer_candidate_email, v_submission_candidate_email;
        END IF;

        IF LOWER(TRIM(v_offer_org_name)) != LOWER(TRIM(v_submission_claimed_company)) THEN
            RAISE EXCEPTION 'Linked official offer issuing organization (%) does not match claimed company (%).', 
                v_offer_org_name, v_submission_claimed_company;
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_validate_verification_reviewer ON verification_records;
CREATE TRIGGER trg_validate_verification_reviewer
BEFORE INSERT ON verification_records
FOR EACH ROW EXECUTE FUNCTION validate_verification_reviewer();

-- 4. Concurrency-safe status synchronization trigger
CREATE OR REPLACE FUNCTION sync_submission_latest_status()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE candidate_offer_submissions
    SET 
        latest_status = CASE 
            WHEN NEW.decision = 'CONFIRMED_GENUINE' THEN 'VERIFIED_GENUINE'
            WHEN NEW.decision IN ('REJECTED_COUNTERFEIT', 'REJECTED_ALTERED') THEN 'REJECTED'
            ELSE 'INCONCLUSIVE'
        END,
        latest_verification_sequence = NEW.sequence_number
    WHERE id = NEW.submission_id
      AND NEW.sequence_number > latest_verification_sequence;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_sync_submission_status ON verification_records;
CREATE TRIGGER trg_sync_submission_status
AFTER INSERT ON verification_records
FOR EACH ROW EXECUTE FUNCTION sync_submission_latest_status();

-- 5. Append-only protection against application updates/deletes
CREATE OR REPLACE FUNCTION prevent_verification_record_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Verification records are append-only audit entries. Updates and deletions are prohibited.';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_protect_verification_records ON verification_records;
CREATE TRIGGER trg_protect_verification_records
BEFORE UPDATE OR DELETE ON verification_records
FOR EACH ROW EXECUTE FUNCTION prevent_verification_record_mutation();
