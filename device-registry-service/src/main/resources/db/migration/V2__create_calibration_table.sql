CREATE TABLE calibration_records (
    calibration_id TEXT PRIMARY KEY,
    device_id TEXT NOT NULL REFERENCES devices(device_id),
    calibrated_at TIMESTAMPTZ,
    sensor_type TEXT,
    result TEXT,
    technician TEXT
);

CREATE INDEX idx_calibration_records_device_id ON calibration_records(device_id);

-- TODO DR-CAL-01, REG-AUD-01: add calibration validity windows and audit fields.
