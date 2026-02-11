package com.fanout.engine.sink;

public final class RestSink extends AbstractMockSink<String> {
    public RestSink(
            String sinkName,
            double rateLimitPerSecond,
            int minLatencyMillis,
            int maxLatencyMillis,
            double failureProbability
    ) {
        super(sinkName, rateLimitPerSecond, minLatencyMillis, maxLatencyMillis, failureProbability);
    }
}
