CREATE TABLE delivery_receipts (
    receipt_id TEXT PRIMARY KEY,
    notification_id TEXT NOT NULL,
    channel TEXT NOT NULL,
    delivered BOOLEAN NOT NULL,
    delivered_at TIMESTAMPTZ NOT NULL,
    message TEXT
);

CREATE INDEX idx_delivery_receipts_notification
    ON delivery_receipts (notification_id, delivered_at DESC);
