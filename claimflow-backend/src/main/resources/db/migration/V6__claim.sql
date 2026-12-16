-- V6__claim.sql (MySQL 8.4)
-- Gap-free per-branch financial-year claim numbering, claim records,
-- attached documents, and estimate line items (BRD 7.3-7.7, Annexure A.2 & A.3).

CREATE TABLE claim_number_sequence (
    id             BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id     CHAR(36)    NOT NULL,
    branch_id      BIGINT      NOT NULL,
    financial_year VARCHAR(16) NOT NULL,
    last_sequence  BIGINT      NOT NULL DEFAULT 0,
    updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_claim_seq_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_claim_seq_branch FOREIGN KEY (company_id, branch_id) REFERENCES branch (company_id, id),
    CONSTRAINT uq_claim_seq_branch_fy UNIQUE (company_id, branch_id, financial_year),
    CONSTRAINT ck_claim_seq_non_negative CHECK (last_sequence >= 0),
    INDEX idx_claim_seq_company_id (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE claim (
    id                         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id                 CHAR(36)     NOT NULL,
    claim_number               VARCHAR(64)  NOT NULL,
    branch_id                  BIGINT       NOT NULL,
    plan_id                    BIGINT       NOT NULL,
    service_partner_id         BIGINT,
    fault_type                 VARCHAR(40)  NOT NULL,
    fault_description          TEXT         NOT NULL,
    date_of_fault              DATE         NOT NULL,
    reported_serial_no         VARCHAR(100),
    current_stage              VARCHAR(40)  NOT NULL,
    partner_override_reason    VARCHAR(500),
    depreciated_value_paise    BIGINT,
    estimate_total_paise       BIGINT,
    approved_amount_paise      BIGINT,
    voucher_amount_paise       BIGINT,
    is_ber                     BIT(1)       NOT NULL DEFAULT b'0',
    is_fourth_claim_in_12m     BIT(1)       NOT NULL DEFAULT b'0',
    is_above_rate_card         BIT(1)       NOT NULL DEFAULT b'0',
    customer_confirmation_code VARCHAR(32),
    reopened_from_claim_id     BIGINT,
    reopen_count               INT          NOT NULL DEFAULT 0,
    reopen_reason              VARCHAR(500),
    cancellation_reason        VARCHAR(500),
    closed_at                  DATETIME(6),
    created_by_user_id         BIGINT       NOT NULL,
    updated_by_user_id         BIGINT       NOT NULL,
    created_at                 DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                 DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_claim_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_claim_branch FOREIGN KEY (company_id, branch_id) REFERENCES branch (company_id, id),
    CONSTRAINT fk_claim_plan FOREIGN KEY (company_id, plan_id) REFERENCES plan (company_id, id),
    CONSTRAINT fk_claim_partner FOREIGN KEY (company_id, service_partner_id) REFERENCES service_partner (company_id, id),
    CONSTRAINT fk_claim_created_by FOREIGN KEY (company_id, created_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT fk_claim_updated_by FOREIGN KEY (company_id, updated_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT uq_claim_company_number UNIQUE (company_id, claim_number),
    CONSTRAINT uq_claim_company_id UNIQUE (company_id, id),
    CONSTRAINT fk_claim_reopened_from FOREIGN KEY (company_id, reopened_from_claim_id) REFERENCES claim (company_id, id),
    INDEX idx_claim_company_id (company_id),
    INDEX idx_claim_company_plan (company_id, plan_id),
    INDEX idx_claim_company_partner (company_id, service_partner_id),
    INDEX idx_claim_company_stage (company_id, current_stage)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE claim_document (
    id                  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id          CHAR(36)     NOT NULL,
    claim_id            BIGINT       NOT NULL,
    document_type       VARCHAR(50)  NOT NULL,
    original_filename   VARCHAR(255) NOT NULL,
    detected_mime_type  VARCHAR(100) NOT NULL,
    file_size_bytes     BIGINT       NOT NULL,
    storage_key         VARCHAR(500) NOT NULL,
    uploaded_by_user_id BIGINT       NOT NULL,
    uploaded_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_claim_doc_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_claim_doc_claim FOREIGN KEY (company_id, claim_id) REFERENCES claim (company_id, id),
    CONSTRAINT fk_claim_doc_user FOREIGN KEY (company_id, uploaded_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT ck_claim_doc_size CHECK (file_size_bytes > 0 AND file_size_bytes <= 8388608),
    INDEX idx_claim_doc_claim (company_id, claim_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE claim_estimate_line (
    id                    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id            CHAR(36)     NOT NULL,
    claim_id              BIGINT       NOT NULL,
    line_number           INT          NOT NULL,
    item_name             VARCHAR(255) NOT NULL,
    line_type             VARCHAR(20)  NOT NULL,
    quantity              INT          NOT NULL,
    unit_rate_paise       BIGINT       NOT NULL,
    amount_paise          BIGINT       NOT NULL,
    approved_amount_paise BIGINT,
    exceeds_rate_card     BIT(1)       NOT NULL DEFAULT b'0',
    created_by_user_id    BIGINT       NOT NULL,
    created_at            DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_estimate_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_estimate_claim FOREIGN KEY (company_id, claim_id) REFERENCES claim (company_id, id),
    CONSTRAINT fk_estimate_user FOREIGN KEY (company_id, created_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT uq_estimate_line_num UNIQUE (company_id, claim_id, line_number),
    CONSTRAINT ck_estimate_qty_positive CHECK (quantity > 0),
    CONSTRAINT ck_estimate_amounts_non_negative CHECK (unit_rate_paise >= 0 AND amount_paise >= 0),
    INDEX idx_estimate_line_claim (company_id, claim_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
