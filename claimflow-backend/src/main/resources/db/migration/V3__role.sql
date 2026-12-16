-- V3__role.sql (MySQL 8.4)
-- System roles scoped by company_id (Administrator, Contact Centre Agent,
-- Claims Executive, Technical Officer, Service Partner, Finance).

CREATE TABLE role (
    id                   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id           CHAR(36)     NOT NULL,
    code                 VARCHAR(50)  NOT NULL,
    name                 VARCHAR(100) NOT NULL,
    description          VARCHAR(500),
    approval_limit_paise BIGINT,
    created_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_role_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT uq_role_company_code UNIQUE (company_id, code),
    CONSTRAINT uq_role_company_id UNIQUE (company_id, id),
    CONSTRAINT ck_role_approval_limit_non_negative CHECK (approval_limit_paise IS NULL OR approval_limit_paise >= 0),
    INDEX idx_role_company_id (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
