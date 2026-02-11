package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.resilience.RetryHandler;

public interface SinkPlugin {
    String type();

    RecordDispatchPipeline create(String sinkName, SinkConfig sinkConfig, RetryHandler retryHandler);
}
