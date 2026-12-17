--liquibase formatted sql logicalFilePath:db/changelog/db.changelog-master.yaml
--changeset demo:005-seed-local-demo-users
CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO app_user (id, user_id, password_hash)
VALUES
    (gen_random_uuid(), 'user1', crypt('password123', gen_salt('bf', 10))),
    (gen_random_uuid(), 'user2', crypt('password456', gen_salt('bf', 10)))
ON CONFLICT (user_id) DO NOTHING;
