// ParserRegistry: chooses the right TabularParser for an uploaded file.
package com.erp.integration.parse;

import java.io.InputStream;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ParserRegistry {

    private final List<TabularParser> parsers;

    public ParserRegistry(List<TabularParser> parsers) {
        this.parsers = parsers;
    }

    public List<ParsedSheet> parse(InputStream content, String filename) {
        for (TabularParser parser : parsers) {
            if (parser.supports(filename)) {
                return parser.parse(content, filename);
            }
        }
        throw new com.erp.shared.exception.BadRequestException(
                "unsupported file type: " + filename + " (supported: csv, xls, xlsx)");
    }
}
