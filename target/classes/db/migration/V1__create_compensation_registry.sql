-- Compensation entries: persists saga compensation commands for reliable rollback
CREATE TABLE IF NOT EXISTS compensation_entries (
    id              VARCHAR(36)  PRIMARY KEY,
    agent_id        VARCHAR(36)  NOT NULL,
    step_id         VARCHAR(36)  NOT NULL,
    step_name       VARCHAR(255) NOT NULL,
    command_type    VARCHAR(100) NOT NULL,
    command_payload TEXT         NOT NULL,
    executed        BOOLEAN      DEFAULT FALSE,
    executed_at     TIMESTAMP    NULL,
    retry_count     INT          DEFAULT 0,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_compensation_agent_pending ON compensation_entries(agent_id, executed);
