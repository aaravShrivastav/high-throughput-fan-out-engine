# High-Throughput Fan-Out Engine

Distributed, bounded-memory data fan-out pipeline that streams large files and dispatches transformed payloads to multiple sinks concurrently with rate limiting, retries, DLQ, and periodic metrics.

## Tech Stack
- Java 21
- Maven
- Jackson
- SnakeYAML
- Guava RateLimiter
- Protobuf
- Avro
- SLF4J + Logback
- JUnit 5
- Mockito

## Folder Structure
```text
.
├── pom.xml
├── README.md
├── docs/
│   └── architecture.md
├── sample-data/
│   ├── input.csv
│   └── input.jsonl
├── src/
│   ├── main/
│   │   ├── java/com/fanout/engine/
│   │   │   ├── FanOutApplication.java
│   │   │   ├── config/
│   │   │   ├── ingestion/
│   │   │   ├── metrics/
│   │   │   ├── model/
│   │   │   ├── orchestration/
│   │   │   ├── parser/
│   │   │   ├── resilience/
│   │   │   ├── sink/
│   │   │   ├── sink/plugin/
│   │   │   └── transform/
│   │   └── resources/
│   │       ├── application.yaml
│   │       ├── logback.xml
│   │       └── META-INF/services/com.fanout.engine.sink.plugin.SinkPlugin
│   └── test/
│       └── java/com/fanout/engine/
│           ├── orchestration/FanOutOrchestratorIntegrationTest.java
│           ├── parser/
│           ├── resilience/RetryHandlerTest.java
│           └── transform/TransformersTest.java
```

## Setup Instructions
1. Ensure Java 21 and Maven are installed.
2. Build and run tests:
   ```bash
   mvn test
   ```
3. Run application (default config path: `src/main/resources/application.yaml`):
   ```bash
   mvn exec:java
   ```
4. Run with custom config:
   ```bash
   mvn exec:java -Dexec.args="path/to/application.yaml"
   ```

## Run with `-Xmx512m`
Use either direct Java launch or Maven JVM args:

```bash
mvn -DargLine="-Xmx512m" test
mvn exec:java -Dexec.jvmArgs="-Xmx512m"
```

The ingestion path uses `BufferedReader` + bounded `ArrayBlockingQueue`, so records are streamed and never fully loaded into memory.

## Configuration (`application.yaml`)
Key properties:
- `inputFilePath`
- `inputFormat` (`csv`, `json`, `jsonl`, `fixed`)
- `queueSize` (bounded queue)
- `workerThreads` (consumer worker count)
- `metricsIntervalSeconds`
- `deadLetterFilePath`
- `retry.maxAttempts` and `retry.baseBackoffMillis`
- `sinks.<sink-name>`:
  - `type` (`rest`, `grpc`, `mq`, `widedb`)
  - `enabled`
  - `rateLimitPerSecond`
  - `minLatencyMillis`
  - `maxLatencyMillis`
  - `failureProbability`

## Architecture Explanation
1. **Ingestion Layer**: `FileStreamer` reads line-by-line via `BufferedReader`, parses each line, and pushes valid records into `ArrayBlockingQueue<Record>`.
2. **Parser Layer**: `RecordParser` strategy (`CsvRecordParser`, `JsonRecordParser`, `FixedWidthRecordParser`) safely drops malformed lines.
3. **Transformation Layer**: `Transformer<T>` strategy (`JsonTransformer`, `XmlTransformer`, `ProtobufTransformer`, `AvroTransformer`).
4. **Distribution Layer**: `Sink<T>` abstraction with mock sinks (`RestSink`, `GrpcSink`, `MqSink`, `WideDbSink`) using async virtual-thread execution.
5. **Orchestration Layer**: `FanOutOrchestrator` consumes queue records and fans out to all pipelines in parallel per record.
6. **Resilience Layer**: `RetryHandler` applies max 3 retries with exponential backoff. Permanent failures are persisted to `DeadLetterWriter`.
7. **Observability Layer**: `MetricsRegistry` (atomic counters) + `MetricsReporter` (prints every 5 seconds).

## Concurrency Model
- Producer runs asynchronously and blocks on `queue.put` under pressure.
- Multiple virtual-thread consumer workers poll queue and process records concurrently.
- For each record, dispatch to all sinks runs in parallel (`CompletableFuture` fan-out).
- Each sink uses its own async executor and rate limiter.
- Metrics counters are thread-safe via `AtomicLong` + concurrent maps.

## Backpressure Explanation
- Queue is bounded (`ArrayBlockingQueue`).
- Producer uses blocking `put` instead of unbounded accumulation.
- If sink throughput drops, consumers slow queue drain, queue fills, and producer blocks.
- This naturally caps memory growth and prevents OOM.

## Design Patterns Used
- **Builder**: immutable `Record` creation.
- **Strategy**: parser and transformer implementations.
- **Factory**: `ParserFactory`, `PipelineFactory`.
- **Plugin/OCP**: sink creation via `SinkPlugin` + `ServiceLoader` so adding a new sink does not change orchestrator.

## Zero Data Loss Accounting
- Global invariant: `totalRead == totalProcessed + parseFailures`.
- Per-sink invariant: for every sink, `successCount + failureCount == totalProcessed`.
- Permanent sink failures are persisted to dead-letter JSONL (`deadLetterFilePath`) for replay.

## Testing
- Parser unit tests:
  - CSV
  - JSON
  - Fixed-width
- Transformer unit tests:
  - JSON/XML/Protobuf/Avro correctness
- Retry unit tests:
  - success-after-retry
  - fail-after-max-attempts
- Orchestrator integration test (Mockito):
  - parallel sink dispatch behavior
  - sink success/failure metric accounting
  - DLQ write verification

## Assumptions
- Input schema is `id`, `name`, `age`.
- JSON input is JSONL (one JSON object per line).
- Fixed-width format defaults to `[0,10)=id`, `[10,40)=name`, `[40,43)=age`.
- Mock sinks simulate network/storage behavior (latency/failure), not real external systems.

## Future Improvements
1. Add persistent checkpointing for restart-from-offset.
2. Add structured metrics export (Prometheus/OpenTelemetry).
3. Add dynamic runtime config reloading for sink throttles.
4. Introduce circuit breakers per sink and adaptive retry policies.
5. Add real sink adapters (HTTP client, gRPC stub, Kafka producer, Cassandra driver).

## AI Prompt Log
Prompt used for this implementation:

> "Read this assignment carefully and complete this without skipping anything , You are a senior distributed systems engineer. Generate a complete, production-ready Java 21 Maven project for the following system: Project Name: High-Throughput Fan-Out Engine ..."
