package com.fanout.engine.resilience;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanout.engine.model.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public final class DeadLetterWriter implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(DeadLetterWriter.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final BufferedWriter writer;
    private final Lock writeLock = new ReentrantLock();

    public DeadLetterWriter(Path deadLetterFile) throws IOException {
        Path parent = deadLetterFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        this.writer = Files.newBufferedWriter(deadLetterFile);
    }

    public void write(Record record, List<String> failedSinks) {
        Map<String, Object> payload = Map.of(
                "timestamp", Instant.now().toString(),
                "record", Map.of(
                        "id", record.id(),
                        "name", record.name(),
                        "age", record.age()
                ),
                "failedSinks", failedSinks
        );

        writeLock.lock();
        try {
            writer.write(OBJECT_MAPPER.writeValueAsString(payload));
            writer.newLine();
            writer.flush();
        } catch (IOException ex) {
            LOGGER.error("Failed writing record to dead letter queue: {}", record, ex);
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void close() {
        try {
            writer.close();
        } catch (IOException ex) {
            LOGGER.error("Failed to close dead letter writer", ex);
        }
    }
}
