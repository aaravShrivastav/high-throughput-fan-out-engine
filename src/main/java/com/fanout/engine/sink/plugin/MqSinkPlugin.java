package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.orchestration.TransformingSinkPipeline;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.MqSink;
import com.fanout.engine.transform.XmlTransformer;

public final class MqSinkPlugin implements SinkPlugin {
    @Override
    public String type() {
        return "mq";
    }

    @Override
    public RecordDispatchPipeline create(String sinkName, SinkConfig sinkConfig, RetryHandler retryHandler) {
        return new TransformingSinkPipeline<>(
                new MqSink(
                        sinkName,
                        sinkConfig.getRateLimitPerSecond(),
                        sinkConfig.getMinLatencyMillis(),
                        sinkConfig.getMaxLatencyMillis(),
                        sinkConfig.getFailureProbability()
                ),
                new XmlTransformer(),
                retryHandler
        );
    }
}
