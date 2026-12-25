CREATE TABLE claim_number_counter (
    branch_id BIGINT NOT NULL,
    claim_year INT NOT NULL,
    last_number BIGINT NOT NULL,
    PRIMARY KEY (branch_id, claim_year),
    CONSTRAINT fk_claim_counter_branch FOREIGN KEY (branch_id) REFERENCES branch(id)
) ENGINE=InnoDB;

ALTER TABLE claim MODIFY COLUMN claim_number VARCHAR(100) NOT NULL;
