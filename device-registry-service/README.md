# Device Registry Service

Spring Boot service skeleton for the Cold Chain Optimizer device registry boundary.

This module is intentionally scaffold-only. It mirrors the telemetry ingestion service's Maven setup, hexagonal package layout, configuration style, and Testcontainers test structure, but business logic is left as TODOs.

## Scope

- Source of truth for device identity and certificate metadata.
- Calibration history storage and query surface.
- Canonical device shadow ownership with Valkey TTL.
- Liveness watchdog that will emit `TELEMETRY_LOST` to `device.alerts`.
- Device fault alerting for `LOW_BATTERY` and `FROZEN_SENSOR`.

## Requirement TODOs

- `FR-ING-08`: canonical last-known-state shadow.
- `FR-ING-06`: backfill/replay should not create stale alerts.
- `FR-UI-06`: telemetry-lost must be visually distinct from nominal state.
- `EC-SEN-01`: liveness watchdog and `TELEMETRY_LOST`.
- `EC-SEN-07`: low-battery fault.
- `EC-SEN-02`: frozen-sensor fault.
- `OBS-METRIC-01`: metrics/logging around watchdog and alerts.

## Build

```bash
mvn clean compile
```

## Future Tests

Skeleton tests are present and disabled until behavior is implemented:

- `LivenessWatchdogServiceTest`
- `DeviceFaultServiceTest`
- `TelemetryLostIT`
- `ShadowUpdateIT`
- `LowBatteryAlertIT`

## Runtime Topics

- Consumes `reefer.telemetry.validated`
- Consumes `device.lifecycle`
- Publishes `device.alerts`
