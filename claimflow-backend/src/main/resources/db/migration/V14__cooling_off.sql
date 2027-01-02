ALTER TABLE plan ADD COLUMN plan_sale_date DATE NULL;
ALTER TABLE claim ADD COLUMN claim_type VARCHAR(40) NULL;
ALTER TABLE claim ADD COLUMN registered_on DATE NULL;

CREATE TABLE cooling_off_audit (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id CHAR(36) NOT NULL,
    plan_number VARCHAR(64) NOT NULL,
    claim_number VARCHAR(100) NOT NULL,
    registered_on DATE NOT NULL,
    decision VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    reviewer VARCHAR(100) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cooling_audit_company FOREIGN KEY (company_id) REFERENCES organisation(company_id),
    INDEX idx_cooling_audit_company_date (company_id, registered_on)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
