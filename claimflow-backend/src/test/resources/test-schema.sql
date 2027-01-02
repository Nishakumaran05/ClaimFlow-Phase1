CREATE TABLE IF NOT EXISTS branch (
    id BIGINT PRIMARY KEY,
    organisation_id BIGINT NOT NULL,
    company_id VARCHAR(36) NOT NULL,
    code VARCHAR(50) NOT NULL,
    UNIQUE (company_id, code)
);
CREATE TABLE IF NOT EXISTS user_branch (
    company_id VARCHAR(36) NOT NULL, user_id BIGINT NOT NULL, branch_id BIGINT NOT NULL,
    PRIMARY KEY (company_id, user_id, branch_id)
);
CREATE TABLE IF NOT EXISTS claim_number_counter (
    branch_id BIGINT NOT NULL, claim_year INT NOT NULL, last_number BIGINT NOT NULL,
    PRIMARY KEY (branch_id, claim_year), FOREIGN KEY (branch_id) REFERENCES branch(id)
);
CREATE TABLE IF NOT EXISTS plan (
    id BIGINT PRIMARY KEY, company_id VARCHAR(36) NOT NULL, plan_no VARCHAR(64) NOT NULL,
    plan_type VARCHAR(30), category VARCHAR(50), invoice_date DATE,
    manufacturer_warranty_months INT, coverage_end_date DATE, plan_sale_date DATE,
    UNIQUE (company_id, plan_no)
);
CREATE TABLE IF NOT EXISTS claim (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, claim_number VARCHAR(100) NOT NULL UNIQUE,
    company_id VARCHAR(36) NOT NULL, branch_id BIGINT NOT NULL, plan_id BIGINT NOT NULL,
    fault_type VARCHAR(40) NOT NULL, fault_description TEXT NOT NULL, date_of_fault DATE NOT NULL,
    current_stage VARCHAR(40) NOT NULL, created_by_user_id BIGINT NOT NULL, updated_by_user_id BIGINT NOT NULL,
    claim_type VARCHAR(40), registered_on DATE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE TABLE IF NOT EXISTS cooling_off_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, company_id VARCHAR(36) NOT NULL,
    plan_number VARCHAR(64) NOT NULL, claim_number VARCHAR(100) NOT NULL, registered_on DATE NOT NULL,
    decision VARCHAR(20) NOT NULL, reason VARCHAR(500) NOT NULL, reviewer VARCHAR(100) NOT NULL,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
