
CREATE TABLE customer_plan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id BIGINT NOT NULL,
    plan_no VARCHAR(50) NOT NULL,
    customer VARCHAR(150),
    mobile VARCHAR(20),
    pincode VARCHAR(10),
    category VARCHAR(100),
    brand_model VARCHAR(200),
    serial_no VARCHAR(100),
    invoice_dt DATE,
    invoice_val DECIMAL(12,2),
    plan_type VARCHAR(50),
    plan_start DATE,
    plan_end DATE,
    retailer VARCHAR(150),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_customer_plan_company
        FOREIGN KEY (company_id) REFERENCES organisation(id)
);
