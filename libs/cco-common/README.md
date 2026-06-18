# cco-common

Pure shared utility library for Cold Chain Optimizer services.

This module has no Spring Boot application, no Kafka, and no service-owned domain logic. It contains only stateless helpers that are safe to reuse across services:

- `Temperature`: canonical Celsius/Fahrenheit conversion.
- `TimeWindow`: from/to `Instant` utility with open-ended bounds.
- `ApiError`: canonical HTTP error shape.
- `CorrelationId`: generation and validation for `X-Correlation-ID`.

Run:

```bash
mvn -pl libs/cco-common clean verify
```
