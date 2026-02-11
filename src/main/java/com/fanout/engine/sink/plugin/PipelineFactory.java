package com.fanout.engine.sink.plugin;

import com.fanout.engine.config.SinkConfig;
import com.fanout.engine.metrics.MetricsRegistry;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.resilience.RetryHandler;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceLoader;

public final class PipelineFactory {
    private final Map<String, SinkPlugin> pluginsByType;

    public PipelineFactory() {
        ServiceLoader<SinkPlugin> loader = ServiceLoader.load(SinkPlugin.class);
        Map<String, SinkPlugin> plugins = new LinkedHashMap<>();
        for (SinkPlugin plugin : loader) {
            plugins.put(plugin.type().toLowerCase(Locale.ROOT), plugin);
        }
        this.pluginsByType = Map.copyOf(plugins);
    }

    public List<RecordDispatchPipeline> createPipelines(
            Map<String, SinkConfig> configuredSinks,
            RetryHandler retryHandler,
            MetricsRegistry metricsRegistry
    ) {
        List<RecordDispatchPipeline> pipelines = new ArrayList<>();

        for (Map.Entry<String, SinkConfig> entry : configuredSinks.entrySet()) {
            String sinkName = entry.getKey();
            SinkConfig sinkConfig = entry.getValue();
            if (sinkConfig == null || !sinkConfig.isEnabled()) {
                continue;
            }

            String sinkType = resolveType(sinkName, sinkConfig);
            SinkPlugin plugin = pluginsByType.get(sinkType.toLowerCase(Locale.ROOT));
            if (plugin == null) {
                throw new IllegalArgumentException("No SinkPlugin registered for type: " + sinkType);
            }

            metricsRegistry.registerSink(sinkName);
            pipelines.add(plugin.create(sinkName, sinkConfig, retryHandler));
        }

        if (pipelines.isEmpty()) {
            throw new IllegalArgumentException("No enabled sinks found in configuration");
        }
        return pipelines;
    }

    private static String resolveType(String sinkName, SinkConfig sinkConfig) {
        String explicitType = sinkConfig.getType();
        return (explicitType == null || explicitType.isBlank()) ? sinkName : explicitType;
    }
}
