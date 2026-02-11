package com.fanout.engine.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanout.engine.model.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public final class JsonRecordParser implements RecordParser {
    private static final Logger LOGGER = LoggerFactory.getLogger(JsonRecordParser.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Optional<Record> parse(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }

        try {
            JsonNode node = OBJECT_MAPPER.readTree(line);
            JsonNode idNode = node.get("id");
            JsonNode nameNode = node.get("name");
            JsonNode ageNode = node.get("age");

            if (idNode == null || nameNode == null || ageNode == null || !ageNode.canConvertToInt()) {
                LOGGER.warn("Malformed JSON line: {}", line);
                return Optional.empty();
            }

            return Optional.of(Record.builder()
                    .id(idNode.asText())
                    .name(nameNode.asText())
                    .age(ageNode.asInt())
                    .build());
        } catch (Exception ex) {
            LOGGER.warn("Unable to parse JSON line: {}", line, ex);
            return Optional.empty();
        }
    }
}
