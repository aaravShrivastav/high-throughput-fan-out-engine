package com.fanout.engine.sink;

public final class MqSink extends AbstractMockSink<String> {
    public MqSink(
            String sinkName,
            double rateLimitPerSecond,
            int minLatencyMillis,
            int maxLatencyMillis,
            double failureProbability
    ) {
        super(sinkName, rateLimitPerSecond, minLatencyMillis, maxLatencyMillis, failureProbability);
    }
}
