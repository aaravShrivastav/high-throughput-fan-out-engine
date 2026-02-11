package com.fanout.engine;

import com.fanout.engine.config.AppConfig;
import com.fanout.engine.config.ConfigLoader;
import com.fanout.engine.ingestion.FileStreamer;
import com.fanout.engine.metrics.MetricsRegistry;
import com.fanout.engine.metrics.MetricsReporter;
import com.fanout.engine.orchestration.FanOutOrchestrator;
import com.fanout.engine.orchestration.RecordDispatchPipeline;
import com.fanout.engine.parser.ParserFactory;
import com.fanout.engine.parser.RecordParser;
import com.fanout.engine.resilience.DeadLetterWriter;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.plugin.PipelineFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class FanOutApplication {
    private static final Logger LOGGER = LoggerFactory.getLogger(FanOutApplication.class);

    private FanOutApplication() {
    }

    public static void main(String[] args) {
        Path configPath = args.length > 0
                ? Path.of(args[0])
                : Path.of("src/main/resources/application.yaml");

        ExecutorService producerExecutor = Executors.newVirtualThreadPerTaskExecutor();

        try {
            AppConfig config = ConfigLoader.load(configPath);
            Path inputPath = Path.of(config.getInputFilePath());
            RecordParser parser = ParserFactory.create(config.getInputFormat(), inputPath);

            MetricsRegistry metricsRegistry = new MetricsRegistry();
            ArrayBlockingQueue<com.fanout.engine.model.Record> queue =
                    new ArrayBlockingQueue<>(config.getQueueSize());

            try (RetryHandler retryHandler = new RetryHandler(
                    config.getRetry().getMaxAttempts(),
                    config.getRetry().getBaseBackoffMillis()
            );
                 DeadLetterWriter deadLetterWriter = new DeadLetterWriter(Path.of(config.getDeadLetterFilePath()));
                 MetricsReporter metricsReporter = new MetricsReporter(
                         metricsRegistry,
                         config.getMetricsIntervalSeconds()
                 )) {

                PipelineFactory pipelineFactory = new PipelineFactory();
                List<RecordDispatchPipeline> pipelines = pipelineFactory.createPipelines(
                        config.getSinks(),
                        retryHandler,
                        metricsRegistry
                );

                FileStreamer fileStreamer = new FileStreamer(inputPath, parser, queue, metricsRegistry);
                CompletableFuture<Void> producerFuture = fileStreamer.start(producerExecutor);

                metricsReporter.start();

                try (FanOutOrchestrator orchestrator = new FanOutOrchestrator(
                        queue,
                        pipelines,
                        metricsRegistry,
                        deadLetterWriter,
                        config.getWorkerThreads()
                )) {
                    orchestrator.runUntilComplete(fileStreamer::isCompleted);
                }

                producerFuture.join();
                validateDataIntegrity(metricsRegistry);
                LOGGER.info("Fan-out engine completed successfully. Final metrics={}", metricsRegistry.snapshot());
            }
        } catch (Exception ex) {
            LOGGER.error("Application failed", ex);
            System.exit(1);
        } finally {
            producerExecutor.shutdown();
            try {
                producerExecutor.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static void validateDataIntegrity(MetricsRegistry metricsRegistry) {
        if (!metricsRegistry.isGlobalAccountingValid()) {
            throw new IllegalStateException(
                    "Zero-data-loss validation failed: totalRead != (processed + parseFailures)"
            );
        }
        if (!metricsRegistry.isPerSinkAccountingValid()) {
            throw new IllegalStateException(
                    "Zero-data-loss validation failed: per-sink (success+failure) != totalProcessed"
            );
        }
    }
}
