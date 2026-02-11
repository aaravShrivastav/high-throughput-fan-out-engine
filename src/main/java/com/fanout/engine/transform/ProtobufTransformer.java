package com.fanout.engine.transform;

import com.fanout.engine.model.Record;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;

public final class ProtobufTransformer implements Transformer<byte[]> {
    @Override
    public byte[] transform(Record record) {
        Struct struct = Struct.newBuilder()
                .putFields("id", Value.newBuilder().setStringValue(record.id()).build())
                .putFields("name", Value.newBuilder().setStringValue(record.name()).build())
                .putFields("age", Value.newBuilder().setNumberValue(record.age()).build())
                .build();
        return struct.toByteArray();
    }
}
