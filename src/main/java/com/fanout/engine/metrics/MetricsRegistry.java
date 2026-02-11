package com.fanout.engine.metrics;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public final class MetricsRegistry {
    private final AtomicLong totalRead = new AtomicLong();
    private final AtomicLong parseFailures = new AtomicLong();
    private final AtomicLong totalProcessed = new AtomicLong();
    private final AtomicLong totalDeadLettered = new AtomicLong();

    private final ConcurrentHashMap<String, AtomicLong> sinkSuccess = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> sinkFailure = new ConcurrentHashMap<>();

    public void registerSink(String sinkName) {
        sinkSuccess.computeIfAbsent(sinkName, ignored -> new AtomicLong());
        sinkFailure.computeIfAbsent(sinkName, ignored -> new AtomicLong());
    }

    public void incrementTotalRead() {
        totalRead.incrementAndGet();
    }

    public void incrementParseFailures() {
        parseFailures.incrementAndGet();
    }

    public void incrementTotalProcessed() {
        totalProcessed.incrementAndGet();
    }

    public void incrementDeadLettered() {
        totalDeadLettered.incrementAndGet();
    }

    public void incrementSinkSuccess(String sinkName) {
        sinkSuccess.computeIfAbsent(sinkName, ignored -> new AtomicLong()).incrementAndGet();
    }

    public void incrementSinkFailure(String sinkName) {
        sinkFailure.computeIfAbsent(sinkName, ignored -> new AtomicLong()).incrementAndGet();
    }

    public long getTotalRead() {
        return totalRead.get();
    }

    public Snapshot snapshot() {
        Map<String, Long> success = copyCounters(sinkSuccess);
        Map<String, Long> failure = copyCounters(sinkFailure);
        return new Snapshot(
                totalRead.get(),
                parseFailures.get(),
                totalProcessed.get(),
                totalDeadLettered.get(),
                success,
                failure
        );
    }

    public boolean isGlobalAccountingValid() {
        long read = totalRead.get();
        long processedOrRejected = totalProcessed.get() + parseFailures.get();
        return read == processedOrRejected;
    }

    public boolean isPerSinkAccountingValid() {
        long processed = totalProcessed.get();
        return sinkSuccess.keySet().stream().allMatch(sinkName ->
                sinkSuccess.getOrDefault(sinkName, new AtomicLong()).get()
                        + sinkFailure.getOrDefault(sinkName, new AtomicLong()).get() == processed
        );
    }

    private static Map<String, Long> copyCounters(ConcurrentHashMap<String, AtomicLong> counters) {
        return counters.entrySet()
                .stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> e.getValue().get()));
    }

    public Set<String> sinkNames() {
        return sinkSuccess.keySet();
    }

    public record Snapshot(
            long totalRead,
            long parseFailures,
            long totalProcessed,
            long totalDeadLettered,
            Map<String, Long> sinkSuccess,
            Map<String, Long> sinkFailure
    ) {
    }
}
