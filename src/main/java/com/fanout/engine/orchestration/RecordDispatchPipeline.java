package com.fanout.engine.orchestration;

import com.fanout.engine.model.Record;

import java.util.concurrent.CompletableFuture;

public interface RecordDispatchPipeline extends AutoCloseable {
    String sinkName();

    CompletableFuture<Boolean> dispatch(Record record);

    @Override
    default void close() {
    }
}
