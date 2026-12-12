CREATE TABLE payment (
    order_id VARCHAR(36) NOT NULL,
    amount_minor BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    reason VARCHAR(64) NULL,
    PRIMARY KEY (order_id)
);

CREATE TABLE outbox (
    id VARCHAR(36) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload JSON NOT NULL,
    order_id VARCHAR(36) NOT NULL,
    published_at DATETIME(6) NULL,
    PRIMARY KEY (id)
);

CREATE INDEX idx_outbox_published_at ON outbox (published_at);

CREATE TABLE processed_inbox (
    event_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (event_id)
);
