package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.orchestration.TransformingSinkPipeline;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.RestSink;
import com.fanout.engine.transform.JsonTransformer;

public final class RestSinkPlugin implements SinkPlugin {
    @Override
    public String type() {
        return "rest";
    }

    @Override
    public RecordDispatchPipeline create(String sinkName, SinkConfig sinkConfig, RetryHandler retryHandler) {
        return new TransformingSinkPipeline<>(
                new RestSink(
                        sinkName,
                        sinkConfig.getRateLimitPerSecond(),
                        sinkConfig.getMinLatencyMillis(),
                        sinkConfig.getMaxLatencyMillis(),
                        sinkConfig.getFailureProbability()
                ),
                new JsonTransformer(),
                retryHandler
        );
    }
}
