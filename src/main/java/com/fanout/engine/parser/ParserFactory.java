package com.fanout.engine.parser;

import java.nio.file.Path;
import java.util.Locale;

public final class ParserFactory {
    private ParserFactory() {
    }

    public static RecordParser create(String explicitFormat, Path inputPath) {
        String format = explicitFormat;
        if (format == null || format.isBlank()) {
            format = inferFromFileName(inputPath.getFileName().toString());
        }

        return switch (format.toLowerCase(Locale.ROOT)) {
            case "csv" -> new CsvRecordParser();
            case "json", "jsonl" -> new JsonRecordParser();
            case "fixed", "fixed-width", "fixedwidth" -> new FixedWidthRecordParser();
            default -> throw new IllegalArgumentException("Unsupported input format: " + format);
        };
    }

    private static String inferFromFileName(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".csv")) {
            return "csv";
        }
        if (lower.endsWith(".json") || lower.endsWith(".jsonl")) {
            return "json";
        }
        if (lower.endsWith(".fw") || lower.endsWith(".fixed")) {
            return "fixed";
        }
        throw new IllegalArgumentException("Cannot infer parser from file extension: " + fileName);
    }
}
