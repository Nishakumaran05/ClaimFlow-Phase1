-- Add company_id to branch table
ALTER TABLE branch
ADD COLUMN company_id BIGINT NULL;
UPDATE branch
SET company_id = organisation_id;
ALTER TABLE branch
MODIFY COLUMN company_id BIGINT NOT NULL,
ADD INDEX idx_branch_company_id (company_id),
ADD CONSTRAINT fk_branch_company
FOREIGN KEY (company_id) REFERENCES organisation(id);
-- Add company_id to app_user table
ALTER TABLE app_user
ADD COLUMN company_id BIGINT NULL;
UPDATE app_user
SET company_id = organisation_id;
ALTER TABLE app_user
MODIFY COLUMN company_id BIGINT NOT NULL,
ADD INDEX idx_app_user_company_id (company_id),
ADD CONSTRAINT fk_app_user_company
FOREIGN KEY (company_id) REFERENCES organisation(id);
-- Add company_id to claim table
ALTER TABLE claim
ADD COLUMN company_id BIGINT NULL;
UPDATE claim
SET company_id = organisation_id;
ALTER TABLE claim
MODIFY COLUMN company_id BIGINT NOT NULL,
ADD INDEX idx_claim_company_id (company_id),
ADD CONSTRAINT fk_claim_company
FOREIGN KEY (company_id) REFERENCES organisation(id);
-- Add company_id to stage_history table
ALTER TABLE stage_history
ADD COLUMN company_id BIGINT NULL;
UPDATE stage_history sh
JOIN claim c ON sh.claim_id = c.id
SET sh.company_id = c.organisation_id;
ALTER TABLE stage_history
MODIFY COLUMN company_id BIGINT NOT NULL,
ADD INDEX idx_stage_history_company_id (company_id),
ADD CONSTRAINT fk_stage_history_company
FOREIGN KEY (company_id) REFERENCES organisation(id);
-- Add company_id to user_branch table
ALTER TABLE user_branch
ADD COLUMN company_id BIGINT NULL;

UPDATE user_branch ub
JOIN branch b ON ub.branch_id = b.id
SET ub.company_id = b.organisation_id;
ALTER TABLE user_branch
MODIFY COLUMN company_id BIGINT NOT NULL,
ADD INDEX idx_user_branch_company_id (company_id),
ADD CONSTRAINT fk_user_branch_company
FOREIGN KEY (company_id) REFERENCES organisation(id);