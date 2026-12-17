--liquibase formatted sql logicalFilePath:db/changelog/db.changelog-master.yaml
--changeset demo:004-create-task
--validCheckSum: ANY
CREATE TABLE IF NOT EXISTS task (
    id UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(5000),
    status VARCHAR(20) NOT NULL,
    created_by_user_id VARCHAR(100) NOT NULL,
    assignee_user_id VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_task PRIMARY KEY (id),
    CONSTRAINT fk_task_creator
        FOREIGN KEY (created_by_user_id) REFERENCES app_user (user_id),
    CONSTRAINT fk_task_assignee
        FOREIGN KEY (assignee_user_id) REFERENCES app_user (user_id)
);

CREATE INDEX IF NOT EXISTS idx_task_creator
    ON task (created_by_user_id);

CREATE INDEX IF NOT EXISTS idx_task_assignee
    ON task (assignee_user_id);
