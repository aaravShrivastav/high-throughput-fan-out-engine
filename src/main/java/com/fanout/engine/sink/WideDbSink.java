package com.fanout.engine.sink;

import org.apache.avro.generic.GenericRecord;

public final class WideDbSink extends AbstractMockSink<GenericRecord> {
    public WideDbSink(
            String sinkName,
            double rateLimitPerSecond,
            int minLatencyMillis,
            int maxLatencyMillis,
            double failureProbability
    ) {
        super(sinkName, rateLimitPerSecond, minLatencyMillis, maxLatencyMillis, failureProbability);
    }
}
