package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.orchestration.TransformingSinkPipeline;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.WideDbSink;
import com.fanout.engine.transform.AvroTransformer;

public final class WideDbSinkPlugin implements SinkPlugin {
    @Override
    public String type() {
        return "widedb";
    }

    @Override
    public RecordDispatchPipeline create(String sinkName, SinkConfig sinkConfig, RetryHandler retryHandler) {
        return new TransformingSinkPipeline<>(
                new WideDbSink(
                        sinkName,
                        sinkConfig.getRateLimitPerSecond(),
                        sinkConfig.getMinLatencyMillis(),
                        sinkConfig.getMaxLatencyMillis(),
                        sinkConfig.getFailureProbability()
                ),
                new AvroTransformer(),
                retryHandler
        );
    }
}
