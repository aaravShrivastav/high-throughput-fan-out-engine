package com.fanout.engine.config;

public class SinkConfig {
    private String type;
    private boolean enabled = true;
    private double rateLimitPerSecond = 100.0d;
    private int minLatencyMillis = 10;
    private int maxLatencyMillis = 50;
    private double failureProbability = 0.01d;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public double getRateLimitPerSecond() {
        return rateLimitPerSecond;
    }

    public void setRateLimitPerSecond(double rateLimitPerSecond) {
        this.rateLimitPerSecond = rateLimitPerSecond;
    }

    public int getMinLatencyMillis() {
        return minLatencyMillis;
    }

    public void setMinLatencyMillis(int minLatencyMillis) {
        this.minLatencyMillis = minLatencyMillis;
    }

    public int getMaxLatencyMillis() {
        return maxLatencyMillis;
    }

    public void setMaxLatencyMillis(int maxLatencyMillis) {
        this.maxLatencyMillis = maxLatencyMillis;
    }

    public double getFailureProbability() {
        return failureProbability;
    }

    public void setFailureProbability(double failureProbability) {
        this.failureProbability = failureProbability;
    }
}
