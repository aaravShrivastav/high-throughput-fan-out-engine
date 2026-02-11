package com.fanout.engine.transform;

import com.fanout.engine.model.Record;

public interface Transformer<T> {
    T transform(Record record);
}
