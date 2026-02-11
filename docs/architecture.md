## High-Throughput Fan-Out Engine Architecture

1. `FileStreamer` reads input with `BufferedReader` line-by-line and blocks on `ArrayBlockingQueue.put`.
2. `FanOutOrchestrator` spins virtual-thread workers that drain the bounded queue.
3. Every worker dispatches each `Record` to all sink pipelines in parallel.
4. Each sink pipeline applies sink-specific transformation strategy then uses `RetryHandler`.
5. Failed sink deliveries after retry are persisted to dead-letter JSONL by `DeadLetterWriter`.
6. `MetricsRegistry` uses atomic counters; `MetricsReporter` logs every 5 seconds.
