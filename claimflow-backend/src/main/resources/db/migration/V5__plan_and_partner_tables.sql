-- V5__plan_and_partner_tables.sql (MySQL 8.4)
-- Service partners, coverage, rate cards, TV brand rules, plans, and CSV import audit tables.
-- Every table carries company_id for strict multi-company tenant isolation.

CREATE TABLE service_partner (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id      CHAR(36)     NOT NULL,
    partner_code    VARCHAR(50)  NOT NULL,
    name            VARCHAR(255) NOT NULL,
    contact_email   VARCHAR(255),
    contact_phone   VARCHAR(20),
    primary_user_id BIGINT,
    is_active       BIT(1)       NOT NULL DEFAULT b'1',
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_service_partner_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_service_partner_user FOREIGN KEY (company_id, primary_user_id) REFERENCES users (company_id, id),
    CONSTRAINT uq_service_partner_company_code UNIQUE (company_id, partner_code),
    CONSTRAINT uq_service_partner_company_id UNIQUE (company_id, id),
    INDEX idx_service_partner_company_id (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE service_partner_coverage (
    id                 BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id         CHAR(36)    NOT NULL,
    service_partner_id BIGINT      NOT NULL,
    pincode            VARCHAR(10) NOT NULL,
    appliance_category VARCHAR(50) NOT NULL,
    is_active          BIT(1)      NOT NULL DEFAULT b'1',
    created_at         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_partner_coverage_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_partner_coverage_partner FOREIGN KEY (company_id, service_partner_id) REFERENCES service_partner (company_id, id),
    CONSTRAINT uq_partner_coverage UNIQUE (company_id, service_partner_id, pincode, appliance_category),
    INDEX idx_partner_coverage_lookup (company_id, pincode, appliance_category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE labour_rate_card (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id         CHAR(36)     NOT NULL,
    appliance_category VARCHAR(50)  NOT NULL,
    labour_item        VARCHAR(150) NOT NULL,
    max_rate_paise     BIGINT       NOT NULL,
    effective_from     DATE         NOT NULL,
    effective_to       DATE,
    is_active          BIT(1)       NOT NULL DEFAULT b'1',
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_rate_card_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT uq_rate_card_item UNIQUE (company_id, appliance_category, labour_item, effective_from),
    CONSTRAINT ck_rate_card_non_negative CHECK (max_rate_paise >= 0),
    INDEX idx_rate_card_company_cat (company_id, appliance_category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE tv_brand_warranty_rule (
    id                           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id                   CHAR(36)     NOT NULL,
    brand_name                   VARCHAR(100) NOT NULL,
    appliance_category           VARCHAR(50)  NOT NULL DEFAULT 'TELEVISION',
    manufacturer_warranty_months INT          NOT NULL,
    is_active                    BIT(1)       NOT NULL DEFAULT b'1',
    created_at                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_tv_brand_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT uq_tv_brand_rule UNIQUE (company_id, brand_name, appliance_category),
    CONSTRAINT ck_tv_warranty_positive CHECK (manufacturer_warranty_months > 0),
    INDEX idx_tv_brand_company_id (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE plan_import_batch (
    id                           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id                   CHAR(36)     NOT NULL,
    file_name                    VARCHAR(255) NOT NULL,
    file_sha256                  VARCHAR(64)  NOT NULL,
    status                       VARCHAR(40)  NOT NULL,
    total_rows                   INT          NOT NULL DEFAULT 0,
    loaded_as_is_count           INT          NOT NULL DEFAULT 0,
    loaded_with_correction_count INT          NOT NULL DEFAULT 0,
    skipped_count                INT          NOT NULL DEFAULT 0,
    started_at                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at                 DATETIME(6),
    initiated_by_user_id         BIGINT,

    CONSTRAINT fk_import_batch_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_import_batch_user FOREIGN KEY (company_id, initiated_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT uq_import_batch_company_id UNIQUE (company_id, id),
    INDEX idx_import_batch_company_sha (company_id, file_sha256)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE plan (
    id                           BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id                   CHAR(36)     NOT NULL,
    plan_no                      VARCHAR(64)  NOT NULL,
    customer_name                VARCHAR(255) NOT NULL,
    mobile                       VARCHAR(20)  NOT NULL,
    pincode                      VARCHAR(10),
    category                     VARCHAR(50)  NOT NULL,
    raw_category                 VARCHAR(100),
    brand_model                  VARCHAR(255),
    serial_no                    VARCHAR(100),
    invoice_date                 DATE,
    invoice_value_paise          BIGINT       NOT NULL DEFAULT 0,
    plan_type                    VARCHAR(30)  NOT NULL,
    raw_plan_type                VARCHAR(100),
    manufacturer_warranty_months INT          NOT NULL DEFAULT 12,
    raw_plan_start               DATE,
    raw_plan_end                 DATE,
    coverage_start_date          DATE         NOT NULL,
    coverage_end_date            DATE         NOT NULL,
    retailer_name                VARCHAR(255),
    status                       VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    total_paid_paise             BIGINT       NOT NULL DEFAULT 0,
    historical_paid_paise        BIGINT       NOT NULL DEFAULT 0,
    import_batch_id              BIGINT,
    created_at                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_plan_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_plan_import_batch FOREIGN KEY (company_id, import_batch_id) REFERENCES plan_import_batch (company_id, id),
    CONSTRAINT uq_plan_company_plan_no UNIQUE (company_id, plan_no),
    CONSTRAINT uq_plan_company_id UNIQUE (company_id, id),
    CONSTRAINT ck_plan_invoice_non_negative CHECK (invoice_value_paise >= 0),
    CONSTRAINT ck_plan_total_paid_non_negative CHECK (total_paid_paise >= 0),
    INDEX idx_plan_company_id (company_id),
    INDEX idx_plan_company_mobile (company_id, mobile),
    INDEX idx_plan_company_serial (company_id, serial_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE plan_import_row_report (
    id                   BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id           CHAR(36)    NOT NULL,
    batch_id             BIGINT      NOT NULL,
    csv_row_number       INT         NOT NULL,
    plan_no              VARCHAR(64),
    outcome              VARCHAR(40) NOT NULL,
    reason_or_correction TEXT,
    created_at           DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_import_row_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_import_row_batch FOREIGN KEY (company_id, batch_id) REFERENCES plan_import_batch (company_id, id),
    INDEX idx_import_row_batch (company_id, batch_id, csv_row_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
