// AdapterRegistryTest: adapter discovery by code and auto-detection.
package com.erp.integration.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.integration.parse.ParsedSheet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AdapterRegistryTest {

    private final AdapterRegistry registry = new AdapterRegistry(List.of(
            new GenericCsvAdapter(), new GenericExcelAdapter()));

    @Test
    void detectsCsvByExtension() {
        ParsedSheet sheet = new ParsedSheet("s", List.of("a"), List.of());
        assertThat(registry.detect("x.csv", sheet)).isPresent();
        assertThat(registry.detect("x.csv", sheet)).get().extracting(ImportAdapter::code).isEqualTo("generic_csv");
    }

    @Test
    void detectsExcelByExtension() {
        ParsedSheet sheet = new ParsedSheet("s", List.of("a"), List.of());
        assertThat(registry.detect("x.xlsx", sheet)).get().extracting(ImportAdapter::code).isEqualTo("generic_excel");
    }

    @Test
    void unknownTypeIsEmpty() {
        assertThat(registry.detect("x.pdf", new ParsedSheet("s", List.of(), List.of()))).isEmpty();
    }

    @Test
    void resolvesByCode() {
        assertThat(registry.byCode("generic_csv")).isPresent();
        assertThat(registry.byCode("missing")).isEmpty();
    }
}
