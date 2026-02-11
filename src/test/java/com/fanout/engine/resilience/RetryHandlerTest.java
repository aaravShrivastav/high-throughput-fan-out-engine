package com.fanout.engine.resilience;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RetryHandlerTest {
    @Test
    void retriesUntilSuccess() {
        try (RetryHandler retryHandler = new RetryHandler(3, 5)) {
            AtomicInteger attempts = new AtomicInteger();
            String result = retryHandler.executeWithRetry(() -> {
                int attempt = attempts.incrementAndGet();
                if (attempt < 3) {
                    return CompletableFuture.failedFuture(new RuntimeException("failed"));
                }
                return CompletableFuture.completedFuture("ok");
            }).join();

            assertEquals("ok", result);
            assertEquals(3, attempts.get());
        }
    }

    @Test
    void failsAfterMaxAttempts() {
        try (RetryHandler retryHandler = new RetryHandler(3, 1)) {
            AtomicInteger attempts = new AtomicInteger();
            assertThrows(CompletionException.class, () ->
                    retryHandler.executeWithRetry(() -> {
                        attempts.incrementAndGet();
                        return CompletableFuture.failedFuture(new RuntimeException("always fails"));
                    }).join()
            );
            assertEquals(3, attempts.get());
        }
    }
}
