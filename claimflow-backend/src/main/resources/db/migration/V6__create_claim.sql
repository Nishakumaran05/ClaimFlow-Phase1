CREATE TABLE IF NOT EXISTS claim (
    id BIGINT NOT NULL AUTO_INCREMENT,
    claim_number VARCHAR(60) NOT NULL,
    organisation_id BIGINT NOT NULL,
    branch_id BIGINT NULL,
    submitted_by BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'SUBMITTED',
    appliance_name VARCHAR(150) NULL,
    issue_description TEXT NULL,
    claim_amount DECIMAL(12,2) NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_claim_number (claim_number),
    KEY idx_claim_org_status (organisation_id, status),
    CONSTRAINT fk_claim_organisation
        FOREIGN KEY (organisation_id) REFERENCES organisation(id),
    CONSTRAINT fk_claim_branch
        FOREIGN KEY (branch_id) REFERENCES branch(id),
    CONSTRAINT fk_claim_submitted_by
        FOREIGN KEY (submitted_by) REFERENCES app_user(id)
) ENGINE=InnoDB;
