package com.fanout.engine.orchestration;

import com.fanout.engine.model.Record;
import com.fanout.engine.resilience.RetryHandler;
import com.fanout.engine.sink.Sink;
import com.fanout.engine.transform.Transformer;

import java.util.concurrent.CompletableFuture;

public final class TransformingSinkPipeline<T> implements RecordDispatchPipeline {
    private final Sink<T> sink;
    private final Transformer<T> transformer;
    private final RetryHandler retryHandler;

    public TransformingSinkPipeline(Sink<T> sink, Transformer<T> transformer, RetryHandler retryHandler) {
        this.sink = sink;
        this.transformer = transformer;
        this.retryHandler = retryHandler;
    }

    @Override
    public String sinkName() {
        return sink.name();
    }

    @Override
    public CompletableFuture<Boolean> dispatch(Record record) {
        final T payload;
        try {
            payload = transformer.transform(record);
        } catch (Exception ex) {
            return CompletableFuture.completedFuture(false);
        }

        return retryHandler.executeWithRetry(
                        () -> sink.send(payload).thenCompose(success -> success
                                ? CompletableFuture.completedFuture(Boolean.TRUE)
                                : CompletableFuture.failedFuture(new IllegalStateException(
                                "Sink dispatch failed for " + sink.name()
                        )))
                )
                .handle((value, error) -> error == null && Boolean.TRUE.equals(value));
    }

    @Override
    public void close() {
        sink.close();
    }
}
