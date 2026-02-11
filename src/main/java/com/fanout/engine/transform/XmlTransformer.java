package com.fanout.engine.transform;

import com.fanout.engine.model.Record;

public final class XmlTransformer implements Transformer<String> {
    @Override
    public String transform(Record record) {
        return "<record>"
                + "<id>" + escapeXml(record.id()) + "</id>"
                + "<name>" + escapeXml(record.name()) + "</name>"
                + "<age>" + record.age() + "</age>"
                + "</record>";
    }

    private static String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
