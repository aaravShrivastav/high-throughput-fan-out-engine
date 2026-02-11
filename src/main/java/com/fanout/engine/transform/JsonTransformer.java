package com.fanout.engine.transform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanout.engine.model.Record;

import java.util.LinkedHashMap;
import java.util.Map;

public final class JsonTransformer implements Transformer<String> {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public String transform(Record record) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", record.id());
        payload.put("name", record.name());
        payload.put("age", record.age());
        try {
            return OBJECT_MAPPER.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to transform record to JSON", ex);
        }
    }
}
