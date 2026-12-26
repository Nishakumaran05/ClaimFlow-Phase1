-- V1__organisation.sql (MySQL 8.4)
-- Multi-company tenant root table. Every business table carries company_id.

CREATE TABLE organisation (
    id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id  CHAR(36)     NOT NULL DEFAULT (UUID()),
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(255) NOT NULL,
    legal_name  VARCHAR(255) NOT NULL,
    city        VARCHAR(100),
    state       VARCHAR(100),
    timezone    VARCHAR(64)  NOT NULL DEFAULT 'Asia/Kolkata',
    currency    VARCHAR(3)   NOT NULL DEFAULT 'INR',
    is_active   BIT(1)       NOT NULL DEFAULT b'1',
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT uq_organisation_company_id UNIQUE (company_id),
    CONSTRAINT uq_organisation_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
