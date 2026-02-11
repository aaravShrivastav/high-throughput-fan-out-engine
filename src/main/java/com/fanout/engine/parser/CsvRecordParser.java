package com.fanout.engine.parser;

import com.fanout.engine.model.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class CsvRecordParser implements RecordParser {
    private static final Logger LOGGER = LoggerFactory.getLogger(CsvRecordParser.class);

    @Override
    public Optional<Record> parse(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }

        List<String> columns = splitCsv(line);
        if (columns.size() < 3) {
            LOGGER.warn("Malformed CSV line: {}", line);
            return Optional.empty();
        }

        String id = stripQuotes(columns.get(0).trim());
        String name = stripQuotes(columns.get(1).trim());
        String ageValue = stripQuotes(columns.get(2).trim());

        if (isHeader(id, name, ageValue)) {
            return Optional.empty();
        }

        try {
            int age = Integer.parseInt(ageValue);
            return Optional.of(Record.builder().id(id).name(name).age(age).build());
        } catch (Exception ex) {
            LOGGER.warn("Unable to parse CSV line: {}", line, ex);
            return Optional.empty();
        }
    }

    private static boolean isHeader(String id, String name, String age) {
        return "id".equalsIgnoreCase(id) && "name".equalsIgnoreCase(name) && "age".equalsIgnoreCase(age);
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static List<String> splitCsv(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
                current.append(ch);
            } else if (ch == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        result.add(current.toString());
        return result;
    }
}
