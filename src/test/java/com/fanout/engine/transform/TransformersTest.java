package com.fanout.engine.transform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanout.engine.model.Record;
import com.google.protobuf.Struct;
import org.apache.avro.generic.GenericRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransformersTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Record RECORD = Record.builder().id("42").name("Tom & Jerry").age(7).build();

    @Test
    void jsonTransformerProducesValidJson() throws Exception {
        JsonTransformer transformer = new JsonTransformer();
        String json = transformer.transform(RECORD);
        JsonNode node = OBJECT_MAPPER.readTree(json);
        assertEquals("42", node.get("id").asText());
        assertEquals("Tom & Jerry", node.get("name").asText());
        assertEquals(7, node.get("age").asInt());
    }

    @Test
    void xmlTransformerEscapesSpecialCharacters() {
        XmlTransformer transformer = new XmlTransformer();
        String xml = transformer.transform(RECORD);
        assertTrue(xml.contains("<id>42</id>"));
        assertTrue(xml.contains("Tom &amp; Jerry"));
        assertTrue(xml.contains("<age>7</age>"));
    }

    @Test
    void protobufTransformerProducesParsablePayload() throws Exception {
        ProtobufTransformer transformer = new ProtobufTransformer();
        byte[] payload = transformer.transform(RECORD);
        Struct parsed = Struct.parseFrom(payload);
        assertEquals("42", parsed.getFieldsOrThrow("id").getStringValue());
        assertEquals("Tom & Jerry", parsed.getFieldsOrThrow("name").getStringValue());
        assertEquals(7, (int) parsed.getFieldsOrThrow("age").getNumberValue());
    }

    @Test
    void avroTransformerProducesExpectedRecord() {
        AvroTransformer transformer = new AvroTransformer();
        GenericRecord payload = transformer.transform(RECORD);
        assertEquals("42", payload.get("id").toString());
        assertEquals("Tom & Jerry", payload.get("name").toString());
        assertEquals(7, payload.get("age"));
    }
}
