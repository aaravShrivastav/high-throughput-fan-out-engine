package com.fanout.engine.orchestration;

import com.fanout.engine.metrics.MetricsRegistry;
import com.fanout.engine.model.Record;
import com.fanout.engine.resilience.DeadLetterWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FanOutOrchestratorIntegrationTest {
    @Mock
    private RecordDispatchPipeline restPipeline;

    @Mock
    private RecordDispatchPipeline grpcPipeline;

    @Test
    void processesQueueAndTracksSinkOutcomes(@TempDir Path tempDir) throws Exception {
        ArrayBlockingQueue<Record> queue = new ArrayBlockingQueue<>(10);
        queue.put(Record.builder().id("1").name("Alice").age(28).build());
        queue.put(Record.builder().id("2").name("Bob").age(35).build());

        MetricsRegistry metricsRegistry = new MetricsRegistry();
        metricsRegistry.registerSink("rest");
        metricsRegistry.registerSink("grpc");
        metricsRegistry.incrementTotalRead();
        metricsRegistry.incrementTotalRead();

        when(restPipeline.sinkName()).thenReturn("rest");
        when(grpcPipeline.sinkName()).thenReturn("grpc");
        when(restPipeline.dispatch(any())).thenReturn(CompletableFuture.completedFuture(true));
        when(grpcPipeline.dispatch(any())).thenAnswer(invocation -> {
            Record record = invocation.getArgument(0);
            return CompletableFuture.completedFuture(!"2".equals(record.id()));
        });

        Path deadLetterPath = tempDir.resolve("dead-letter.jsonl");
        try (DeadLetterWriter deadLetterWriter = new DeadLetterWriter(deadLetterPath);
             FanOutOrchestrator orchestrator = new FanOutOrchestrator(
                     queue,
                     List.of(restPipeline, grpcPipeline),
                     metricsRegistry,
                     deadLetterWriter,
                     2
             )) {
            orchestrator.runUntilComplete(() -> true);
        }

        MetricsRegistry.Snapshot snapshot = metricsRegistry.snapshot();
        assertEquals(2L, snapshot.totalProcessed());
        assertEquals(2L, snapshot.sinkSuccess().get("rest"));
        assertEquals(0L, snapshot.sinkFailure().get("rest"));
        assertEquals(1L, snapshot.sinkSuccess().get("grpc"));
        assertEquals(1L, snapshot.sinkFailure().get("grpc"));
        assertEquals(1L, snapshot.totalDeadLettered());
        assertTrue(metricsRegistry.isGlobalAccountingValid());
        assertTrue(metricsRegistry.isPerSinkAccountingValid());

        List<String> dlqLines = Files.readAllLines(deadLetterPath);
        assertEquals(1, dlqLines.size());

        verify(restPipeline, times(2)).dispatch(any());
        verify(grpcPipeline, times(2)).dispatch(any());
    }
}
