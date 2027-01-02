-- Coverage uses the existing plan and claim foreign keys from V5/V6.
CREATE INDEX idx_claim_company_plan_fault ON claim (company_id, plan_id, date_of_fault);
