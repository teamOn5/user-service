ALTER TABLE users ADD COLUMN active_email VARCHAR(254) NULL;

UPDATE users
SET active_email = email
WHERE status = 'ACTIVE';

CREATE UNIQUE INDEX uk_users_active_email ON users (active_email);
