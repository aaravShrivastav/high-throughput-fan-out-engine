package com.fanout.engine.parser;

import com.fanout.engine.model.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public final class FixedWidthRecordParser implements RecordParser {
    private static final Logger LOGGER = LoggerFactory.getLogger(FixedWidthRecordParser.class);

    private final int idStart;
    private final int idEnd;
    private final int nameStart;
    private final int nameEnd;
    private final int ageStart;
    private final int ageEnd;

    public FixedWidthRecordParser() {
        this(0, 10, 10, 40, 40, 43);
    }

    public FixedWidthRecordParser(int idStart, int idEnd, int nameStart, int nameEnd, int ageStart, int ageEnd) {
        this.idStart = idStart;
        this.idEnd = idEnd;
        this.nameStart = nameStart;
        this.nameEnd = nameEnd;
        this.ageStart = ageStart;
        this.ageEnd = ageEnd;
    }

    @Override
    public Optional<Record> parse(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        if (line.length() < ageEnd) {
            LOGGER.warn("Malformed fixed-width line (too short): {}", line);
            return Optional.empty();
        }

        try {
            String id = line.substring(idStart, idEnd).trim();
            String name = line.substring(nameStart, nameEnd).trim();
            int age = Integer.parseInt(line.substring(ageStart, ageEnd).trim());
            return Optional.of(Record.builder().id(id).name(name).age(age).build());
        } catch (Exception ex) {
            LOGGER.warn("Unable to parse fixed-width line: {}", line, ex);
            return Optional.empty();
        }
    }
}
