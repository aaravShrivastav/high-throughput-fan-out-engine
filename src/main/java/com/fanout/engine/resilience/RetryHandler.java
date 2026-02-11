package com.fanout.engine.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class RetryHandler implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(RetryHandler.class);

    private final int maxAttempts;
    private final long baseBackoffMillis;
    private final ScheduledExecutorService scheduler;

    public RetryHandler(int maxAttempts, long baseBackoffMillis) {
        if (maxAttempts <= 0) {
            throw new IllegalArgumentException("maxAttempts must be > 0");
        }
        if (baseBackoffMillis < 0) {
            throw new IllegalArgumentException("baseBackoffMillis must be >= 0");
        }
        this.maxAttempts = maxAttempts;
        this.baseBackoffMillis = baseBackoffMillis;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public <T> CompletableFuture<T> executeWithRetry(Supplier<CompletableFuture<T>> action) {
        Objects.requireNonNull(action, "action");
        return attempt(action, 1);
    }

    private <T> CompletableFuture<T> attempt(Supplier<CompletableFuture<T>> action, int attemptNumber) {
        CompletableFuture<T> result = new CompletableFuture<>();
        try {
            CompletableFuture<T> currentAttempt = action.get();
            currentAttempt.whenComplete((value, error) -> {
                if (error == null) {
                    result.complete(value);
                    return;
                }
                if (attemptNumber >= maxAttempts) {
                    result.completeExceptionally(error);
                    return;
                }

                long delayMillis = computeDelayMillis(attemptNumber);
                LOGGER.warn(
                        "Retrying after failure (attempt {}/{}, next delay={}ms)",
                        attemptNumber + 1,
                        maxAttempts,
                        delayMillis,
                        error
                );
                scheduler.schedule(
                        () -> attempt(action, attemptNumber + 1).whenComplete((v, e) -> {
                            if (e == null) {
                                result.complete(v);
                            } else {
                                result.completeExceptionally(e);
                            }
                        }),
                        delayMillis,
                        TimeUnit.MILLISECONDS
                );
            });
        } catch (Exception ex) {
            if (attemptNumber >= maxAttempts) {
                result.completeExceptionally(ex);
            } else {
                long delayMillis = computeDelayMillis(attemptNumber);
                scheduler.schedule(
                        () -> attempt(action, attemptNumber + 1).whenComplete((v, e) -> {
                            if (e == null) {
                                result.complete(v);
                            } else {
                                result.completeExceptionally(e);
                            }
                        }),
                        delayMillis,
                        TimeUnit.MILLISECONDS
                );
            }
        }
        return result;
    }

    private long computeDelayMillis(int attemptNumber) {
        return baseBackoffMillis * (1L << Math.max(0, attemptNumber - 1));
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
