ALTER TABLE customer_plan ADD COLUMN manufacturer_warranty_months INT NULL;
ALTER TABLE claim ADD COLUMN customer_plan_id BIGINT NULL;
ALTER TABLE claim ADD COLUMN fault_date DATE NULL;
ALTER TABLE claim ADD CONSTRAINT fk_claim_customer_plan
    FOREIGN KEY (customer_plan_id) REFERENCES customer_plan(id);
