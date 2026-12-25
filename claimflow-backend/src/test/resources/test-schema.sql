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
