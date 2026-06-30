# Device Registry Service

V1 MVP service for device shadow state, liveness, and device-level cold-chain faults.

## Implemented V1 Behavior

- Consumes validated telemetry from `reefer.telemetry.validated`.
- Maintains a last-known device shadow in Valkey.
- Exposes device views with liveness, last telemetry timestamp, container/carrier identity, and coordinates when available.
- Runs a scheduled liveness watchdog.
- Publishes `TELEMETRY_LOST` alerts to `device.alerts`.
- Detects and publishes low-battery alerts.
- Tracks frozen-sensor state in the device shadow and domain service.
- Persists basic device records and calibration records in Postgres.

## Runtime Topics

- Consumes `reefer.telemetry.validated`
- Consumes `device.lifecycle`
- Publishes `device.alerts`

## Verified By Tests

- `LivenessWatchdogServiceTest`
- `DeviceFaultServiceTest`
- `TelemetryLostIT` when Docker/Testcontainers is available
- `ShadowUpdateIT` when Docker/Testcontainers is available
- `LowBatteryAlertIT` when Docker/Testcontainers is available

Run unit tests from the repository root:

```bash
mvn -pl device-registry-service -am test
```

Run full service verification with Docker available:

```bash
mvn -pl device-registry-service -am verify
```

## Known V1 Limitations

- Device identity is basic MVP identity, not a full source-of-truth device-management system.
- Certificate lifecycle metadata and certificate persistence are intentionally incomplete for V1.
- Calibration persistence exists, but full calibration validity windows and audit provenance are deferred.
- `device.lifecycle` is consumed as a boundary placeholder; full lifecycle command handling is V2+.
- Watchdog and alert metrics are present through the service stack, but dedicated operational dashboards are not part of V1.

## Deferred To V2+

- Per-device certificate rotation/revocation workflow.
- Certificate metadata table and query APIs.
- Calibration drift analytics and validity-window enforcement.
- Rich device ownership/tenant model.
