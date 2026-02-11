package com.fanout.engine.parser;

import com.fanout.engine.model.Record;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonRecordParserTest {
    private final JsonRecordParser parser = new JsonRecordParser();

    @Test
    void parsesValidJsonLine() {
        Optional<Record> parsed = parser.parse("{\"id\":\"10\",\"name\":\"Julia\",\"age\":31}");
        assertTrue(parsed.isPresent());
        assertEquals("10", parsed.get().id());
        assertEquals("Julia", parsed.get().name());
        assertEquals(31, parsed.get().age());
    }

    @Test
    void returnsEmptyForMalformedJsonLine() {
        Optional<Record> parsed = parser.parse("{\"id\":\"10\",\"name\":\"Julia\"}");
        assertTrue(parsed.isEmpty());
    }

    @Test
    void returnsEmptyOnInvalidJson() {
        Optional<Record> parsed = parser.parse("this-is-not-json");
        assertTrue(parsed.isEmpty());
    }
}
