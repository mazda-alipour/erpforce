// CsvTabularParserTest: delimiter sniffing, quoted values and Persian content.
package com.erp.integration.parse;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvTabularParserTest {

    private final CsvTabularParser parser = new CsvTabularParser();

    private ParsedSheet parse(String content) {
        return parser.parse(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), "file.csv").get(0);
    }

    @Test
    void parsesCommaSeparatedRows() {
        ParsedSheet sheet = parse("name,phone\nعلی,0912\nمریم,0913\n");
        assertThat(sheet.headers()).containsExactly("name", "phone");
        assertThat(sheet.rows()).hasSize(2);
        assertThat(sheet.rows().get(0)).containsExactly("علی", "0912");
    }

    @Test
    void parsesSemicolonSeparatedRows() {
        ParsedSheet sheet = parse("name;price\nگوشی;۱۲٫۵\n");
        assertThat(sheet.headers()).containsExactly("name", "price");
        assertThat(sheet.rows().get(0)).containsExactly("گوشی", "۱۲٫۵");
    }

    @Test
    void parsesTabSeparatedRows() {
        ParsedSheet sheet = parse("name\tphone\nA\tB\n");
        assertThat(sheet.headers()).containsExactly("name", "phone");
    }

    @Test
    void skipsEmptyLines() {
        ParsedSheet sheet = parse("a,b\n\n1,2\n\n");
        assertThat(sheet.rows()).hasSize(1);
    }

    @Test
    void handlesQuotedValuesWithDelimiters() {
        ParsedSheet sheet = parse("name,address\n\"علی\",\"تهران, خیابان اول\"\n");
        assertThat(sheet.rows().get(0)).containsExactly("علی", "تهران, خیابان اول");
    }

    @Test
    void supportsOnlyCsvFiles() {
        assertThat(parser.supports("a.csv")).isTrue();
        assertThat(parser.supports("a.xlsx")).isFalse();
    }
}
