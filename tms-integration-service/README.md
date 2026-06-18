# tms-integration-service

Anti-corruption layer between agent proposals and the external carrier TMS.

The service treats `agent.actions.proposed` as untrusted, validates every action server-side, executes only allow-listed TMS operations, stores idempotent outcomes in Postgres, and emits canonical `tms.actions.executed` events from `libs/cco-events`.

## Run

```bash
mvn clean verify
```

Integration tests use Kafka, Postgres, and WireMock.

## Notes

- `notification-service` still uses its local `TmsActionExecuted` record; it should migrate to `com.cco.events.tms.TmsActionExecuted` in a follow-up.
- The HTTP TMS adapter only calls expedite/rollback endpoints and sends the scoped credential from config.
