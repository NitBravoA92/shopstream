CREATE TABLE notification (
    order_id VARCHAR(36) NOT NULL,
    message VARCHAR(512) NOT NULL,
    PRIMARY KEY (order_id)
);

CREATE TABLE processed_inbox (
    event_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (event_id)
);
