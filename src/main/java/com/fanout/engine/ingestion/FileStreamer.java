package com.fanout.engine.ingestion;

import com.fanout.engine.metrics.MetricsRegistry;
import com.fanout.engine.model.Record;
import com.fanout.engine.parser.RecordParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

public final class FileStreamer {
    private static final Logger LOGGER = LoggerFactory.getLogger(FileStreamer.class);

    private final Path inputPath;
    private final RecordParser recordParser;
    private final ArrayBlockingQueue<Record> queue;
    private final MetricsRegistry metricsRegistry;
    private final AtomicBoolean completed = new AtomicBoolean(false);

    public FileStreamer(
            Path inputPath,
            RecordParser recordParser,
            ArrayBlockingQueue<Record> queue,
            MetricsRegistry metricsRegistry
    ) {
        this.inputPath = inputPath;
        this.recordParser = recordParser;
        this.queue = queue;
        this.metricsRegistry = metricsRegistry;
    }

    public CompletableFuture<Void> start(ExecutorService producerExecutor) {
        return CompletableFuture.runAsync(this::stream, producerExecutor);
    }

    public boolean isCompleted() {
        return completed.get();
    }

    private void stream() {
        try (BufferedReader reader = Files.newBufferedReader(inputPath)) {
            String line;
            while ((line = reader.readLine()) != null) {
                metricsRegistry.incrementTotalRead();
                Optional<Record> parsed = recordParser.parse(line);
                if (parsed.isPresent()) {
                    // Backpressure: put() blocks producer when queue is full, preventing unbounded memory growth.
                    queue.put(parsed.get());
                } else {
                    metricsRegistry.incrementParseFailures();
                }
            }
            LOGGER.info("File streaming completed for {}", inputPath);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to stream file: " + inputPath, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("File streaming interrupted", ex);
        } finally {
            completed.set(true);
        }
    }
}
