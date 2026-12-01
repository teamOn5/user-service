CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_uuid CHAR(36) NOT NULL,
    login_id VARCHAR(50) NULL,
    active_login_id VARCHAR(50) NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NULL,
    nickname VARCHAR(50) NULL,
    login_type VARCHAR(20) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    deleted_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_user_uuid UNIQUE (user_uuid),
    CONSTRAINT uk_users_active_login_id UNIQUE (active_login_id),
    INDEX idx_users_email_status (email, status)
) ENGINE=InnoDB;

CREATE TABLE auth_outbox (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id CHAR(36) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    aggregate_id CHAR(36) NOT NULL,
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_auth_outbox_event_id UNIQUE (event_id),
    INDEX idx_auth_outbox_published_created (published, created_at)
) ENGINE=InnoDB;
