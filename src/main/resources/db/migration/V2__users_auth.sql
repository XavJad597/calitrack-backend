-- V2: users + authentication tables
--
-- Conventions used in all migrations:
--  * every user-owned table references users(id) ON DELETE CASCADE, so
--    deleting one users row deletes the whole account (account deletion);
--  * enums are text + CHECK (easy to change later, no Postgres enum types);
--  * ROW LEVEL SECURITY is enabled without policies: Supabase exposes the
--    public schema through its REST API, and RLS with no policy blocks that.
--    The backend connects as the table owner / postgres role and bypasses RLS.

CREATE TABLE users (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    email         text        NOT NULL,
    password_hash text        NOT NULL,                -- BCrypt
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT users_email_key       UNIQUE (email),
    CONSTRAINT users_email_lowercase CHECK (email = lower(email))
);

-- Refresh tokens are stored hashed so they can be revoked and a database
-- leak does not leak usable tokens.
CREATE TABLE refresh_tokens (
    id         bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash text        NOT NULL,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,                            -- NULL = still active
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash)
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

-- 6-digit password-reset codes: only a million possible values, so the
-- attempt counter + expiry are what make them safe.
CREATE TABLE password_reset_codes (
    id         bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    code_hash  text        NOT NULL,
    attempts   smallint    NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_password_reset_codes_user ON password_reset_codes (user_id, created_at DESC);

ALTER TABLE users                ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens       ENABLE ROW LEVEL SECURITY;
ALTER TABLE password_reset_codes ENABLE ROW LEVEL SECURITY;
