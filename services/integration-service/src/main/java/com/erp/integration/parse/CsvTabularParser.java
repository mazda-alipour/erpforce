// CsvTabularParser: delimiter-sniffing CSV reader producing one sheet per file.
package com.erp.integration.parse;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.springframework.stereotype.Component;

@Component
public class CsvTabularParser implements TabularParser {

    @Override
    public boolean supports(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".csv");
    }

    @Override
    public List<ParsedSheet> parse(InputStream content, String filename) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(content, StandardCharsets.UTF_8))) {
            reader.mark(8192);
            String sample = reader.readLine();
            reader.reset();
            char delimiter = sniffDelimiter(sample);
            CSVParser parser = CSVFormat.DEFAULT.builder()
                    .setDelimiter(delimiter)
                    .setIgnoreEmptyLines(true)
                    .build()
                    .parse(reader);
            List<String> headers = new ArrayList<>();
            List<List<String>> rows = new ArrayList<>();
            boolean first = true;
            for (var record : parser) {
                List<String> values = record.stream().map(String::trim).toList();
                if (values.stream().allMatch(String::isBlank)) {
                    continue;
                }
                if (first) {
                    headers.addAll(values);
                    first = false;
                } else {
                    rows.add(values);
                }
            }
            return List.of(new ParsedSheet(filename, headers, rows));
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("CSV parse failed: " + exc.getMessage());
        }
    }

    private char sniffDelimiter(String line) {
        if (line == null) {
            return ',';
        }
        long commas = line.chars().filter(ch -> ch == ',').count();
        long semicolons = line.chars().filter(ch -> ch == ';').count();
        long tabs = line.chars().filter(ch -> ch == '\t').count();
        if (semicolons > commas && semicolons >= tabs) {
            return ';';
        }
        if (tabs > commas && tabs > semicolons) {
            return '\t';
        }
        return ',';
    }
}
