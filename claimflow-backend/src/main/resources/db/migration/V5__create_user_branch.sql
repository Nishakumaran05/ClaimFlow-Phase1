CREATE TABLE IF NOT EXISTS user_branch (
    user_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, branch_id),
    CONSTRAINT fk_user_branch_user
        FOREIGN KEY (user_id) REFERENCES app_user(id),
    CONSTRAINT fk_user_branch_branch
        FOREIGN KEY (branch_id) REFERENCES branch(id)
) ENGINE=InnoDB;
