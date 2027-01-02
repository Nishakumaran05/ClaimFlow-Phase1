CREATE TABLE IF NOT EXISTS branch (
    id BIGINT PRIMARY KEY,
    organisation_id BIGINT NOT NULL,
    company_id BIGINT NOT NULL,
    code VARCHAR(50) NOT NULL,
    UNIQUE (organisation_id, code)
);
CREATE TABLE IF NOT EXISTS claim_number_counter (
    branch_id BIGINT NOT NULL,
    claim_year INT NOT NULL,
    last_number BIGINT NOT NULL,
    PRIMARY KEY (branch_id, claim_year),
    FOREIGN KEY (branch_id) REFERENCES branch(id)
);
CREATE TABLE IF NOT EXISTS claim (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    claim_number VARCHAR(100) NOT NULL UNIQUE,
    organisation_id BIGINT NOT NULL,
    company_id BIGINT NOT NULL,
    branch_id BIGINT,
    submitted_by BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED'
);

CREATE TABLE IF NOT EXISTS customer_plan (
    id BIGINT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    plan_type VARCHAR(50),
    category VARCHAR(100),
    invoice_dt DATE,
    manufacturer_warranty_months INT,
    plan_end DATE
);
ALTER TABLE claim ADD COLUMN IF NOT EXISTS customer_plan_id BIGINT;
ALTER TABLE claim ADD COLUMN IF NOT EXISTS fault_date DATE;

CREATE TABLE IF NOT EXISTS claim_document_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    claim_id BIGINT NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    document_reference VARCHAR(500) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS stage_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    claim_id BIGINT NOT NULL,
    company_id BIGINT NOT NULL,
    previous_stage VARCHAR(40),
    new_stage VARCHAR(40) NOT NULL,
    changed_by BIGINT,
    remarks VARCHAR(1000),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE claim ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
