package com.fanout.engine.metrics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class MetricsReporter implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(MetricsReporter.class);

    private final MetricsRegistry metricsRegistry;
    private final int intervalSeconds;
    private final ScheduledExecutorService scheduler;

    private volatile long lastProcessed = 0L;
    private volatile long lastReportNanos = System.nanoTime();

    public MetricsReporter(MetricsRegistry metricsRegistry, int intervalSeconds) {
        this.metricsRegistry = metricsRegistry;
        this.intervalSeconds = intervalSeconds;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::printMetrics, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    private void printMetrics() {
        try {
            MetricsRegistry.Snapshot snapshot = metricsRegistry.snapshot();
            long now = System.nanoTime();
            long processedDelta = snapshot.totalProcessed() - lastProcessed;
            double elapsedSeconds = (now - lastReportNanos) / 1_000_000_000.0d;
            double throughput = elapsedSeconds > 0 ? (processedDelta / elapsedSeconds) : 0.0d;

            lastProcessed = snapshot.totalProcessed();
            lastReportNanos = now;

            LOGGER.info(
                    "METRICS @ {} | totalRead={} parseFailures={} processed={} deadLettered={} throughput={} rec/s "
                            + "| perSinkSuccess={} perSinkFailure={} | globalAccounted={} perSinkAccounted={}",
                    Instant.now(),
                    snapshot.totalRead(),
                    snapshot.parseFailures(),
                    snapshot.totalProcessed(),
                    snapshot.totalDeadLettered(),
                    String.format("%.2f", throughput),
                    snapshot.sinkSuccess(),
                    snapshot.sinkFailure(),
                    metricsRegistry.isGlobalAccountingValid(),
                    metricsRegistry.isPerSinkAccountingValid()
            );
        } catch (Exception ex) {
            LOGGER.error("Failed to print metrics", ex);
        }
    }

    @Override
    public void close() {
        scheduler.shutdown();
        try {
            scheduler.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
