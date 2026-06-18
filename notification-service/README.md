# notification-service

`notification-service` owns alert delivery for the Cold Chain Optimizer. It keeps two planes separate:

- `ColdChainAlert`: dispatch/operator alert plane for cargo health risk.
- `CarrierNotification`: carrier/driver action plane for required action.

The service consumes canonical `cco-events` messages from `reefer.risk.state` and `device.alerts`, persists alert lifecycle state in Postgres, deduplicates risk transitions in Valkey, confirms delivery with receipts, and publishes outbound delivery records to `notifications.outbound`.

## Tested behavior

- `NotificationRouterTest`: pure routing rules for risk transitions, device alerts, and duplicate decisions.
- `AlertLifecycleServiceTest`: acknowledge, snooze-with-reason, and critical no-auto-resolve lifecycle rules.
- `NotificationPipelineIT`: Kafka + Postgres + Valkey flow for a critical risk transition and idempotent duplicate suppression.
- `AlertLifecycleIT`: REST ack/snooze endpoints update persisted lifecycle state.

## Run

From the repository root:

```bash
mvn -pl libs/cco-events,notification-service -am clean verify
```

From `notification-service`, first install the shared schema library if it is not already in your local Maven cache:

```bash
mvn -f ../libs/cco-events/pom.xml install
mvn clean verify
```

## Current limitations

- `tms.actions.executed` uses a local minimal record until `tms-integration-service` promotes it to `cco-events`.
- SMS is intentionally not implemented in the MVP. The channel port is ready for a future paid provider.
- The SMTP channel is implemented, but local/test configuration uses the log channel to keep tests free and deterministic.
