package com.fanout.engine.sink;

import com.google.common.util.concurrent.RateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public abstract class AbstractMockSink<T> implements Sink<T> {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractMockSink.class);

    private final String sinkName;
    private final RateLimiter rateLimiter;
    private final ExecutorService executorService;
    private final int minLatencyMillis;
    private final int maxLatencyMillis;
    private final double failureProbability;

    protected AbstractMockSink(
            String sinkName,
            double rateLimitPerSecond,
            int minLatencyMillis,
            int maxLatencyMillis,
            double failureProbability
    ) {
        if (rateLimitPerSecond <= 0) {
            throw new IllegalArgumentException("rateLimitPerSecond must be > 0");
        }
        if (minLatencyMillis < 0 || maxLatencyMillis < minLatencyMillis) {
            throw new IllegalArgumentException("Latency bounds are invalid");
        }
        if (failureProbability < 0 || failureProbability > 1) {
            throw new IllegalArgumentException("failureProbability must be within [0, 1]");
        }

        this.sinkName = sinkName;
        this.rateLimiter = RateLimiter.create(rateLimitPerSecond);
        this.executorService = Executors.newVirtualThreadPerTaskExecutor();
        this.minLatencyMillis = minLatencyMillis;
        this.maxLatencyMillis = maxLatencyMillis;
        this.failureProbability = failureProbability;
    }

    @Override
    public final String name() {
        return sinkName;
    }

    @Override
    public CompletableFuture<Boolean> send(T data) {
        return CompletableFuture.supplyAsync(() -> {
            rateLimiter.acquire();
            simulateLatency();
            boolean success = ThreadLocalRandom.current().nextDouble() >= failureProbability;
            if (success) {
                LOGGER.debug("Sink={} sent payload successfully", sinkName);
            } else {
                LOGGER.warn("Sink={} simulated failure for payload", sinkName);
            }
            return success;
        }, executorService).exceptionally(error -> {
            LOGGER.error("Sink={} failed with exception", sinkName, error);
            return false;
        });
    }

    private void simulateLatency() {
        int latencyMillis = ThreadLocalRandom.current().nextInt(minLatencyMillis, maxLatencyMillis + 1);
        try {
            TimeUnit.MILLISECONDS.sleep(latencyMillis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Sink execution interrupted", ex);
        }
    }

    @Override
    public void close() {
        executorService.shutdown();
        try {
            executorService.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
