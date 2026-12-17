--liquibase formatted sql logicalFilePath:db/changelog/db.changelog-master.yaml
--changeset demo:003-index-revoked-token-expiration
--validCheckSum: ANY
CREATE INDEX IF NOT EXISTS idx_revoked_token_expires_at
    ON revoked_token (expires_at);
