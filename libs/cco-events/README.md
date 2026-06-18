# cco-events

Shared JSON Kafka event records for Cold Chain Optimizer.

This is a library, not a service. It has no Spring Boot application, no REST
endpoints, and no Kafka listeners. Services should depend on this jar for
canonical message records and typed JSON serde helpers.

## Usage

Add the module dependency from another Maven service:

```xml
<dependency>
    <groupId>com.cco</groupId>
    <artifactId>cco-events</artifactId>
    <version>${project.version}</version>
</dependency>
```

Use records under `com.cco.events.*` for Kafka payloads and
`CcoObjectMapper` / `JsonSerdes` for consistent JSON handling.

## Versioning Policy

- Adding optional fields is a minor-version change.
- Renaming or removing fields is a breaking change.
- Records tolerate unknown JSON fields for forward compatibility.
- This pass keeps JSON because existing services use Spring Kafka JSON
  serializers/deserializers. Avro/schema-registry migration should be separate.
