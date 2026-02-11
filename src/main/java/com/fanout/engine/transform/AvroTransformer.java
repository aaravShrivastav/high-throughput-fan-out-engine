package com.fanout.engine.transform;

import com.fanout.engine.model.Record;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;

public final class AvroTransformer implements Transformer<GenericRecord> {
    private static final Schema SCHEMA = new Schema.Parser().parse("""
            {
              "type": "record",
              "name": "RecordPayload",
              "namespace": "com.fanout.engine.avro",
              "fields": [
                {"name": "id", "type": "string"},
                {"name": "name", "type": "string"},
                {"name": "age", "type": "int"}
              ]
            }
            """);

    @Override
    public GenericRecord transform(Record record) {
        GenericRecord genericRecord = new GenericData.Record(SCHEMA);
        genericRecord.put("id", record.id());
        genericRecord.put("name", record.name());
        genericRecord.put("age", record.age());
        return genericRecord;
    }
}
