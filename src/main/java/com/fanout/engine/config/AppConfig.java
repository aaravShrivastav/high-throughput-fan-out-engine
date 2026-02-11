package com.fanout.engine.config;

import java.util.LinkedHashMap;
import java.util.Map;

public class AppConfig {
    private String inputFilePath = "sample-data/input.csv";
    private String inputFormat = "";
    private int queueSize = 1000;
    private int workerThreads = Runtime.getRuntime().availableProcessors();
    private int metricsIntervalSeconds = 5;
    private String deadLetterFilePath = "build/dead-letter-records.jsonl";
    private RetryConfig retry = new RetryConfig();
    private Map<String, SinkConfig> sinks = new LinkedHashMap<>();

    public String getInputFilePath() {
        return inputFilePath;
    }

    public void setInputFilePath(String inputFilePath) {
        this.inputFilePath = inputFilePath;
    }

    public String getInputFormat() {
        return inputFormat;
    }

    public void setInputFormat(String inputFormat) {
        this.inputFormat = inputFormat;
    }

    public int getQueueSize() {
        return queueSize;
    }

    public void setQueueSize(int queueSize) {
        this.queueSize = queueSize;
    }

    public int getWorkerThreads() {
        return workerThreads;
    }

    public void setWorkerThreads(int workerThreads) {
        this.workerThreads = workerThreads;
    }

    public int getMetricsIntervalSeconds() {
        return metricsIntervalSeconds;
    }

    public void setMetricsIntervalSeconds(int metricsIntervalSeconds) {
        this.metricsIntervalSeconds = metricsIntervalSeconds;
    }

    public String getDeadLetterFilePath() {
        return deadLetterFilePath;
    }

    public void setDeadLetterFilePath(String deadLetterFilePath) {
        this.deadLetterFilePath = deadLetterFilePath;
    }

    public RetryConfig getRetry() {
        return retry;
    }

    public void setRetry(RetryConfig retry) {
        this.retry = retry;
    }

    public Map<String, SinkConfig> getSinks() {
        return sinks;
    }

    public void setSinks(Map<String, SinkConfig> sinks) {
        this.sinks = sinks;
    }

    public void validate() {
        if (inputFilePath == null || inputFilePath.isBlank()) {
            throw new IllegalArgumentException("inputFilePath is required");
        }
        if (queueSize <= 0) {
            throw new IllegalArgumentException("queueSize must be > 0");
        }
        if (workerThreads <= 0) {
            throw new IllegalArgumentException("workerThreads must be > 0");
        }
        if (metricsIntervalSeconds <= 0) {
            throw new IllegalArgumentException("metricsIntervalSeconds must be > 0");
        }
        if (retry == null) {
            throw new IllegalArgumentException("retry config is required");
        }
        if (retry.getMaxAttempts() <= 0) {
            throw new IllegalArgumentException("retry.maxAttempts must be > 0");
        }
        if (retry.getBaseBackoffMillis() < 0) {
            throw new IllegalArgumentException("retry.baseBackoffMillis must be >= 0");
        }
        if (sinks == null || sinks.isEmpty()) {
            throw new IllegalArgumentException("At least one sink configuration is required");
        }
    }
}
