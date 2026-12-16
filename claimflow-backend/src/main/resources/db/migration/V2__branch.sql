-- V2__branch.sql (MySQL 8.4)
-- Regional / operational branches belonging to an organisation.

CREATE TABLE branch (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id      CHAR(36)     NOT NULL,
    organisation_id BIGINT       NOT NULL,
    code            VARCHAR(50)  NOT NULL,
    name            VARCHAR(255) NOT NULL,
    region          VARCHAR(100) NOT NULL,
    pincode         VARCHAR(10),
    state           VARCHAR(100),
    is_active       BIT(1)       NOT NULL DEFAULT b'1',
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_branch_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_branch_organisation FOREIGN KEY (organisation_id) REFERENCES organisation (id),
    CONSTRAINT uq_branch_company_code UNIQUE (company_id, code),
    CONSTRAINT uq_branch_company_id UNIQUE (company_id, id),
    INDEX idx_branch_company_id (company_id),
    INDEX idx_branch_company_region (company_id, region)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
