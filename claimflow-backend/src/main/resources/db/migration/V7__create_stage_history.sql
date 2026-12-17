CREATE TABLE IF NOT EXISTS stage_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    claim_id BIGINT NOT NULL,
    previous_stage VARCHAR(40) NULL,
    new_stage VARCHAR(40) NOT NULL,
    changed_by BIGINT NULL,
    remarks VARCHAR(1000) NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_stage_history_claim_changed (claim_id, changed_at),
    CONSTRAINT fk_stage_history_claim
        FOREIGN KEY (claim_id) REFERENCES claim(id),
    CONSTRAINT fk_stage_history_user
        FOREIGN KEY (changed_by) REFERENCES app_user(id)
) ENGINE=InnoDB;
