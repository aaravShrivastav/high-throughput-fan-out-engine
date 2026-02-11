package com.fanout.engine.sink;

public final class GrpcSink extends AbstractMockSink<byte[]> {
    public GrpcSink(
            String sinkName,
            double rateLimitPerSecond,
            int minLatencyMillis,
            int maxLatencyMillis,
            double failureProbability
    ) {
        super(sinkName, rateLimitPerSecond, minLatencyMillis, maxLatencyMillis, failureProbability);
    }
}
