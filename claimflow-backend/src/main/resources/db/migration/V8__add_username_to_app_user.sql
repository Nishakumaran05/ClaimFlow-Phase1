ALTER TABLE app_user
    ADD COLUMN username VARCHAR(120) NULL AFTER id;

UPDATE app_user
SET username = SUBSTRING_INDEX(email, '@', 1)
WHERE username IS NULL;

ALTER TABLE app_user
    MODIFY COLUMN username VARCHAR(120) NOT NULL,
    ADD UNIQUE KEY uk_app_user_username (username);
