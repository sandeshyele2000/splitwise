ALTER TABLE users ADD COLUMN avatar JSONB;
ALTER TABLE users ADD COLUMN avatar_version BIGINT NOT NULL DEFAULT 0 CHECK (avatar_version >= 0);
