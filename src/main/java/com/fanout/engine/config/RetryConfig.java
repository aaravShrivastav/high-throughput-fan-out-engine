package com.fanout.engine.config;

public class RetryConfig {
    private int maxAttempts = 3;
    private long baseBackoffMillis = 100L;

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public long getBaseBackoffMillis() {
        return baseBackoffMillis;
    }

    public void setBaseBackoffMillis(long baseBackoffMillis) {
        this.baseBackoffMillis = baseBackoffMillis;
    }
}
