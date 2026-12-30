INSERT INTO fraud_rules (code, name, description, enabled, weight, threshold, window_seconds) VALUES
('HIGH_AMOUNT',        'High amount',             'Amount at or above the configured threshold',                    TRUE, 60, 10000, NULL),
('VELOCITY_WINDOW',    'Velocity window',         'Too many transactions on one account inside the window',         TRUE, 35, 4,     600),
('RAPID_FIRE',         'Rapid frequency',         'Back-to-back transactions within seconds',                       TRUE, 30, 2,     60),
('UNUSUAL_LOCATION',   'Unusual location',        'Country differs from home country and has no approved history',  TRUE, 30, NULL,  NULL),
('REPEATED_FAILURES',  'Repeated failures',       'Several failed attempts inside the window',                      TRUE, 30, 3,     1800),
('UNUSUAL_ACTIVITY',   'Unusual account activity','Amount far above the account''s recent average (multiplier)',    TRUE, 30, 5,     NULL),
('SUSPICIOUS_DEVICE',  'Suspicious device',       'Device is on the suspicious device list',                        TRUE, 40, NULL,  NULL),
('LIMIT_BREACH',       'Account limit breach',    'Single transaction or rolling 24h total exceeds account limits', TRUE, 30, NULL,  86400);

INSERT INTO fraud_settings (id, flag_threshold, block_threshold) VALUES (1, 60, 80);
