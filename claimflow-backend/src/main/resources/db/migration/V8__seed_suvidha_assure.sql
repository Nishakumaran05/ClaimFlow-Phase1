-- V8__seed_suvidha_assure.sql (MySQL 8.4)
-- Idempotent seed data for the initial tenant: Suvidha Assure Services Private Limited (Noida),
-- its initial operating branches, and the six BRD roles.

INSERT IGNORE INTO organisation (company_id, code, name, legal_name, city, state, timezone, currency, is_active)
VALUES (
    '11111111-1111-1111-1111-111111111111',
    'SAS',
    'Suvidha Assure',
    'Suvidha Assure Services Private Limited',
    'Noida',
    'Uttar Pradesh',
    'Asia/Kolkata',
    'INR',
    b'1'
);

INSERT IGNORE INTO branch (company_id, organisation_id, code, name, region, pincode, state, is_active)
SELECT
    o.company_id,
    o.id,
    b.code,
    b.name,
    b.region,
    b.pincode,
    b.state,
    b'1'
FROM organisation o
CROSS JOIN (
    SELECT 'NOIDA_HQ' AS code, 'Noida Contact Centre & HQ' AS name, 'Delhi NCR' AS region, '201301' AS pincode, 'Uttar Pradesh' AS state
    UNION ALL
    SELECT 'DELHI_NCR', 'Delhi NCR Regional Office', 'Delhi NCR', '110024', 'Delhi'
    UNION ALL
    SELECT 'LUCKNOW', 'Lucknow Regional Office', 'Lucknow', '226001', 'Uttar Pradesh'
) AS b
WHERE o.code = 'SAS';

INSERT IGNORE INTO role (company_id, code, name, description, approval_limit_paise)
SELECT
    o.company_id,
    r.code,
    r.name,
    r.description,
    r.approval_limit_paise
FROM organisation o
CROSS JOIN (
    SELECT 'ADMINISTRATOR' AS code, 'Administrator' AS name, 'Manages users, rate cards, limits, and service partner list' AS description, CAST(NULL AS SIGNED) AS approval_limit_paise
    UNION ALL
    SELECT 'CONTACT_CENTRE_AGENT', 'Contact Centre Agent', 'Registers claims and updates customer details', NULL
    UNION ALL
    SELECT 'CLAIMS_EXECUTIVE', 'Claims Executive', 'Approves repair estimates up to Rs. 8,000', 800000
    UNION ALL
    SELECT 'TECHNICAL_OFFICER', 'Technical Officer', 'Approves above-limit estimates, 4th repair claims, above-rate-card labour, and all replacements', NULL
    UNION ALL
    SELECT 'SERVICE_PARTNER', 'Service Partner', 'Views own assigned claims only; diagnoses, submits estimate, closes job', NULL
    UNION ALL
    SELECT 'FINANCE', 'Finance', 'Reviews approved amounts and performs financial audits', NULL
) AS r
WHERE o.code = 'SAS';
