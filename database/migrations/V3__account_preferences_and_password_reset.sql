ALTER TABLE users
    ADD COLUMN currency CHAR(3) NOT NULL DEFAULT 'INR',
    ADD COLUMN time_zone VARCHAR(100) NOT NULL DEFAULT 'Asia/Kolkata',
    ADD COLUMN auth_version INTEGER NOT NULL DEFAULT 0;

CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    used_at     TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens(user_id, expires_at);
