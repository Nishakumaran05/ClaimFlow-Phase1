-- V4__users.sql (MySQL 8.4)
-- Users and user-to-branch assignments (BRD R1, R2, R3).

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id    CHAR(36)     NOT NULL,
    role_id       BIGINT       NOT NULL,
    username      VARCHAR(100) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    is_active     BIT(1)       NOT NULL DEFAULT b'1',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_users_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_users_role FOREIGN KEY (company_id, role_id) REFERENCES role (company_id, id),
    CONSTRAINT uq_users_company_username UNIQUE (company_id, username),
    CONSTRAINT uq_users_company_email UNIQUE (company_id, email),
    CONSTRAINT uq_users_company_id UNIQUE (company_id, id),
    INDEX idx_users_company_id (company_id),
    INDEX idx_users_company_role (company_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_branch (
    id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    company_id CHAR(36)    NOT NULL,
    user_id    BIGINT      NOT NULL,
    branch_id  BIGINT      NOT NULL,
    is_primary BIT(1)      NOT NULL DEFAULT b'0',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_user_branch_company_id FOREIGN KEY (company_id) REFERENCES organisation (company_id),
    CONSTRAINT fk_user_branch_user FOREIGN KEY (company_id, user_id) REFERENCES users (company_id, id),
    CONSTRAINT fk_user_branch_branch FOREIGN KEY (company_id, branch_id) REFERENCES branch (company_id, id),
    CONSTRAINT uq_user_branch_company_pair UNIQUE (company_id, user_id, branch_id),
    INDEX idx_user_branch_company_id (company_id),
    INDEX idx_user_branch_user (company_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
