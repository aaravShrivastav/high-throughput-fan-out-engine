package com.fanout.engine.orchestration;

import com.fanout.engine.metrics.MetricsRegistry;
import com.fanout.engine.model.Record;
import com.fanout.engine.resilience.DeadLetterWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

public final class FanOutOrchestrator implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(FanOutOrchestrator.class);

    private final ArrayBlockingQueue<Record> queue;
    private final List<RecordDispatchPipeline> pipelines;
    private final MetricsRegistry metricsRegistry;
    private final DeadLetterWriter deadLetterWriter;
    private final int workerThreads;
    private final ExecutorService workerExecutor;

    public FanOutOrchestrator(
            ArrayBlockingQueue<Record> queue,
            List<RecordDispatchPipeline> pipelines,
            MetricsRegistry metricsRegistry,
            DeadLetterWriter deadLetterWriter,
            int workerThreads
    ) {
        this.queue = queue;
        this.pipelines = List.copyOf(pipelines);
        this.metricsRegistry = metricsRegistry;
        this.deadLetterWriter = deadLetterWriter;
        this.workerThreads = workerThreads;
        this.workerExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public void runUntilComplete(BooleanSupplier producerFinished) {
        List<CompletableFuture<Void>> workers = IntStream.range(0, workerThreads)
                .mapToObj(i -> CompletableFuture.runAsync(() -> workerLoop(producerFinished), workerExecutor))
                .toList();

        CompletableFuture.allOf(workers.toArray(new CompletableFuture[0])).join();
    }

    private void workerLoop(BooleanSupplier producerFinished) {
        try {
            while (true) {
                // Exit only after producer completed and queue has been drained.
                if (producerFinished.getAsBoolean() && queue.isEmpty()) {
                    return;
                }

                Record record = queue.poll(200, TimeUnit.MILLISECONDS);
                if (record == null) {
                    continue;
                }
                processRecord(record);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Worker interrupted");
        }
    }

    private void processRecord(Record record) {
        List<CompletableFuture<SinkOutcome>> sinkTasks = pipelines.stream()
                .map(pipeline -> pipeline.dispatch(record)
                        .handle((success, error) -> new SinkOutcome(
                                pipeline.sinkName(),
                                error == null && Boolean.TRUE.equals(success)
                        )))
                .toList();

        CompletableFuture.allOf(sinkTasks.toArray(new CompletableFuture[0])).join();

        List<String> failedSinks = new ArrayList<>();
        for (CompletableFuture<SinkOutcome> sinkTask : sinkTasks) {
            SinkOutcome outcome = sinkTask.join();
            if (outcome.success()) {
                metricsRegistry.incrementSinkSuccess(outcome.sinkName());
            } else {
                metricsRegistry.incrementSinkFailure(outcome.sinkName());
                failedSinks.add(outcome.sinkName());
            }
        }

        metricsRegistry.incrementTotalProcessed();

        if (!failedSinks.isEmpty()) {
            deadLetterWriter.write(record, failedSinks);
            metricsRegistry.incrementDeadLettered();
        }
    }

    @Override
    public void close() {
        pipelines.forEach(RecordDispatchPipeline::close);
        workerExecutor.shutdown();
        try {
            workerExecutor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private record SinkOutcome(String sinkName, boolean success) {
    }
}
