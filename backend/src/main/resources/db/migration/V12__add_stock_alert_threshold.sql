INSERT INTO settings (code, value) VALUES ('STOCK_ALERT_THRESHOLD', 10);

ALTER TABLE settings
    ADD CONSTRAINT settings_stock_alert_range CHECK (code <> 'STOCK_ALERT_THRESHOLD' OR value BETWEEN 0 AND 1000000);
