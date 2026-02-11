package com.fanout.engine.parser;

import com.fanout.engine.model.Record;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixedWidthRecordParserTest {
    private final FixedWidthRecordParser parser = new FixedWidthRecordParser();

    @Test
    void parsesValidFixedWidthLine() {
        String line = pad("1", 10) + pad("Alice", 30) + pad("28", 3);
        Optional<Record> parsed = parser.parse(line);
        assertTrue(parsed.isPresent());
        assertEquals("1", parsed.get().id());
        assertEquals("Alice", parsed.get().name());
        assertEquals(28, parsed.get().age());
    }

    @Test
    void returnsEmptyForShortLine() {
        Optional<Record> parsed = parser.parse("short");
        assertTrue(parsed.isEmpty());
    }

    private static String pad(String value, int length) {
        return String.format("%1$-" + length + "s", value);
    }
}
