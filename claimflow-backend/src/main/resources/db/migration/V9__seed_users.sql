-- V9__seed_users.sql (MySQL 8.4)
-- Idempotent seed users for Suvidha Assure across all 6 BRD roles, plus user_branch mappings.
-- Passwords are stored as BCrypt hashes (never plaintext).

INSERT IGNORE INTO users (company_id, role_id, username, full_name, email, password_hash, is_active)
SELECT
    o.company_id,
    r.id,
    u.username,
    u.full_name,
    u.email,
    u.password_hash,
    b'1'
FROM organisation o
JOIN role r ON r.company_id = o.company_id
JOIN (
    SELECT 'CONTACT_CENTRE_AGENT' AS role_code, 'naveen.dsouza' AS username, 'Naveen DSouza' AS full_name, 'naveen.dsouza@claimflow.local' AS email, '$2a$10$xjVrLmJ5EKq.NGXyLu9cZuPDVfjOgDe3f9pH56RcrY0No/23HmVV2' AS password_hash
    UNION ALL
    SELECT 'ADMINISTRATOR', 'admin.sas', 'Suvidha Administrator', 'admin.sas@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
    UNION ALL
    SELECT 'CONTACT_CENTRE_AGENT', 'agent.noida', 'Noida Contact Agent', 'agent.noida@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
    UNION ALL
    SELECT 'CLAIMS_EXECUTIVE', 'claims.exec', 'Claims Executive', 'claims.exec@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
    UNION ALL
    SELECT 'TECHNICAL_OFFICER', 'tech.officer', 'Technical Officer', 'tech.officer@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
    UNION ALL
    SELECT 'SERVICE_PARTNER', 'partner.noida', 'Noida Service Partner', 'partner.noida@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
    UNION ALL
    SELECT 'FINANCE', 'finance.sas', 'Finance Auditor', 'finance.sas@claimflow.local', '$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom'
) AS u ON u.role_code = r.code
WHERE o.code = 'SAS';

INSERT IGNORE INTO user_branch (company_id, user_id, branch_id, is_primary)
SELECT
    u.company_id,
    u.id,
    b.id,
    b'1'
FROM users u
JOIN branch b ON b.company_id = u.company_id AND b.code = 'NOIDA_HQ'
WHERE u.company_id = '11111111-1111-1111-1111-111111111111'
  AND u.username IN (
      'naveen.dsouza',
      'admin.sas',
      'agent.noida',
      'claims.exec',
      'tech.officer',
      'partner.noida',
      'finance.sas'
  );
