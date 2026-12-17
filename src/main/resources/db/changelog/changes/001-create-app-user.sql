--liquibase formatted sql logicalFilePath:db/changelog/db.changelog-master.yaml
--changeset demo:001-create-app-user
--validCheckSum: ANY
CREATE TABLE IF NOT EXISTS app_user (
    id UUID NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (id),
    CONSTRAINT uk_app_user_user_id UNIQUE (user_id)
);
