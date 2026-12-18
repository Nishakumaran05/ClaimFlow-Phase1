-- V7__claim_stage_history.sql (MySQL 8.4)
-- Immutable audit log of every claim stage transition, reopen, cancellation, and correction
-- (BRD R3, R11-R14, Section 10, Acceptance #9).

CREATE TABLE claim_stage_history (
    id                 BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id         CHAR(36)    NOT NULL,
    claim_id           BIGINT      NOT NULL,
    from_stage         VARCHAR(40),
    to_stage           VARCHAR(40) NOT NULL,
    action_type        VARCHAR(30) NOT NULL DEFAULT 'TRANSITION',
    changed_by_user_id BIGINT      NOT NULL,
    branch_id          BIGINT      NOT NULL,
    changed_at         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reason             VARCHAR(500),
    remarks            TEXT,
    previous_entry_id  BIGINT,

    CONSTRAINT fk_stage_history_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_stage_history_claim FOREIGN KEY (company_id, claim_id) REFERENCES claim (company_id, id),
    CONSTRAINT fk_stage_history_user FOREIGN KEY (company_id, changed_by_user_id) REFERENCES users (company_id, id),
    CONSTRAINT fk_stage_history_branch FOREIGN KEY (company_id, branch_id) REFERENCES branch (company_id, id),
    CONSTRAINT uq_stage_history_company_id UNIQUE (company_id, id),
    CONSTRAINT fk_stage_history_prev FOREIGN KEY (company_id, previous_entry_id) REFERENCES claim_stage_history (company_id, id),
    INDEX idx_stage_history_claim (company_id, claim_id, changed_at),
    INDEX idx_stage_history_user (company_id, changed_by_user_id),
    INDEX idx_stage_history_branch (company_id, branch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
