package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.orchestration.TransformingSinkPipeline;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.GrpcSink;
import com.fanout.engine.transform.ProtobufTransformer;

public final class GrpcSinkPlugin implements SinkPlugin {
    @Override
    public String type() {
        return "grpc";
    }

    @Override
    public RecordDispatchPipeline create(String sinkName, SinkConfig sinkConfig, RetryHandler retryHandler) {
        return new TransformingSinkPipeline<>(
                new GrpcSink(
                        sinkName,
                        sinkConfig.getRateLimitPerSecond(),
                        sinkConfig.getMinLatencyMillis(),
                        sinkConfig.getMaxLatencyMillis(),
                        sinkConfig.getFailureProbability()
                ),
                new ProtobufTransformer(),
                retryHandler
        );
    }
}
