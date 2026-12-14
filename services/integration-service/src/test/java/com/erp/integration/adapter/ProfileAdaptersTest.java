// ProfileAdaptersTest: every named product profile is schema-valid, detected and maps its fixture cleanly.
package com.erp.integration.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.integration.canonical.CanonicalSchemas;
import com.erp.integration.canonical.EntityType;
import com.erp.integration.mapping.MappingApplier;
import com.erp.integration.parse.CsvTabularParser;
import com.erp.integration.parse.ParsedSheet;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class ProfileAdaptersTest {

    private final ProfileAdapterLoader loader = newLoader();

    private static ProfileAdapterLoader newLoader() {
        try {
            return new ProfileAdapterLoader(
                    new PathMatchingResourcePatternResolver(), new ObjectMapper());
        } catch (java.io.IOException exc) {
            throw new IllegalStateException(exc);
        }
    }
    private final CsvTabularParser parser = new CsvTabularParser();

    @Test
    void loadsAllNamedProductProfiles() {
        assertThat(loader.adapters().size()).isGreaterThanOrEqualTo(55);
        assertThat(loader.adapters().stream().map(adapter -> adapter.profile().code()).distinct().count())
                .isEqualTo(loader.adapters().size());
    }

    @Test
    void everyProfileTargetFieldExistsInCanonicalSchema() {
        for (ProfileBasedFileAdapter adapter : loader.adapters()) {
            EntityType entityType = adapter.profile().toMappingProfile().entityType();
            var schema = CanonicalSchemas.forType(entityType);
            for (var column : adapter.profile().columns()) {
                assertThat(schema.hasField(column.targetField()))
                        .as("profile %s field %s", adapter.code(), column.targetField())
                        .isTrue();
            }
        }
    }

    @Test
    void everyProfileDetectsAndMapsItsFixtureWithoutErrors() throws Exception {
        for (ProfileBasedFileAdapter adapter : loader.adapters()) {
            String fixtureName = adapter.profile().code() + ".csv";
            Optional<InputStream> fixture = Optional.ofNullable(getClass()
                    .getResourceAsStream("/fixtures/" + fixtureName));
            assertThat(fixture).as("fixture %s", fixtureName).isPresent();
            byte[] bytes = fixture.get().readAllBytes();
            ParsedSheet sheet = parser.parse(new ByteArrayInputStream(bytes), fixtureName).get(0);

            assertThat(adapter.detect(fixtureName, sheet)).as("detect %s", fixtureName).isTrue();

            List<List<String>> rows = sheet.rows();
            MappingApplier.ParsedTable table = new MappingApplier.ParsedTable(sheet.headers(), rows);
            MappingApplier.MappingReport report = adapter.mapAndValidate(table, null, null);
            assertThat(report.errorCount())
                    .as("map %s: %s", fixtureName, report.rows().stream()
                            .filter(row -> !row.errors().isEmpty()).findFirst())
                    .isZero();
            assertThat(report.validCount()).isEqualTo(rows.size());
        }
    }

    @Test
    void filenameHintDetectionWinsOverHeaderDetection() throws Exception {
        ProfileBasedFileAdapter holoo = loader.adapters().stream()
                .filter(adapter -> adapter.code().equals("holoo-customer")).findFirst().orElseThrow();
        assertThat(holoo.detect("holoo_export_anything.csv", null)).isTrue();
        assertThat(holoo.detect("unknown.csv", null)).isFalse();
    }

    @Test
    void registryResolvesProfileAdapterByCode() {
        AdapterRegistry registry = new AdapterRegistry(
                List.of(new GenericCsvAdapter(), new GenericExcelAdapter()), loader);
        assertThat(registry.byCode("holoo-customer")).isPresent();
        assertThat(registry.byCode("generic_csv")).isPresent();
        assertThat(registry.all().size()).isGreaterThanOrEqualTo(57);
    }
}
