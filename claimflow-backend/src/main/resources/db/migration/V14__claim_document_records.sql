CREATE TABLE claim_document_record (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    claim_id BIGINT NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    document_reference VARCHAR(500) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_document_record_claim FOREIGN KEY (claim_id) REFERENCES claim(id),
    INDEX idx_document_record_claim (claim_id)
) ENGINE=InnoDB;
