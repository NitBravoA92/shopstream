CREATE TABLE stock_item (
    sku VARCHAR(64) NOT NULL,
    quantity_on_hand INT NOT NULL,
    PRIMARY KEY (sku)
);

INSERT INTO stock_item (sku, quantity_on_hand) VALUES ('MUG', 10);
INSERT INTO stock_item (sku, quantity_on_hand) VALUES ('RARE', 1);

CREATE TABLE stock_reservation (
    order_id VARCHAR(36) NOT NULL,
    sku VARCHAR(64) NOT NULL,
    quantity INT NOT NULL,
    released TINYINT(1) NOT NULL,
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
