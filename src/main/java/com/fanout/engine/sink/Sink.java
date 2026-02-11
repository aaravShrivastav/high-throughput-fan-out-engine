package com.fanout.engine.sink;

import java.util.concurrent.CompletableFuture;

public interface Sink<T> extends AutoCloseable {
    String name();

    CompletableFuture<Boolean> send(T data);

    @Override
    default void close() {
    }
}
