--liquibase formatted sql logicalFilePath:db/changelog/db.changelog-master.yaml
--changeset demo:002-create-revoked-token
--validCheckSum: ANY
CREATE TABLE IF NOT EXISTS revoked_token (
    token_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_revoked_token PRIMARY KEY (token_id)
);
