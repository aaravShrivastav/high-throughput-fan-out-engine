package com.fanout.engine.parser;

import com.fanout.engine.model.Record;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvRecordParserTest {
    private final CsvRecordParser parser = new CsvRecordParser();

    @Test
    void parsesValidCsvLine() {
        Optional<Record> parsed = parser.parse("1,Alice,29");
        assertTrue(parsed.isPresent());
        assertEquals("1", parsed.get().id());
        assertEquals("Alice", parsed.get().name());
        assertEquals(29, parsed.get().age());
    }

    @Test
    void skipsHeaderLine() {
        Optional<Record> parsed = parser.parse("id,name,age");
        assertTrue(parsed.isEmpty());
    }

    @Test
    void returnsEmptyForMalformedLine() {
        Optional<Record> parsed = parser.parse("broken,csv");
        assertTrue(parsed.isEmpty());
    }
}
