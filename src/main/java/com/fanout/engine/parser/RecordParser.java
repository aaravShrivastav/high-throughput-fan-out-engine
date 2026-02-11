package com.fanout.engine.parser;

import com.fanout.engine.model.Record;

import java.util.Optional;

public interface RecordParser {
    Optional<Record> parse(String line);
}
