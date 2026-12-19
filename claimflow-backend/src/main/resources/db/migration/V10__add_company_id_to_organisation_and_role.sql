
-- Add company_id to organisation
ALTER TABLE organisation
ADD COLUMN company_id BIGINT NULL;

UPDATE organisation
SET company_id = id
WHERE company_id IS NULL;

ALTER TABLE organisation
ADD INDEX idx_organisation_company_id (company_id);

ALTER TABLE organisation
ADD CONSTRAINT fk_organisation_company
FOREIGN KEY (company_id) REFERENCES organisation(id);


-- Add company_id to role
ALTER TABLE role
ADD COLUMN company_id BIGINT NOT NULL;

ALTER TABLE role
DROP INDEX uk_role_name;

ALTER TABLE role
ADD CONSTRAINT uk_role_company_name
UNIQUE (company_id, name);

ALTER TABLE role
ADD INDEX idx_role_company_id (company_id);

ALTER TABLE role
ADD CONSTRAINT fk_role_company
FOREIGN KEY (company_id) REFERENCES organisation(id);
