// MappingApplier: converts raw header/row pairs into typed canonical rows with per-field errors.
package com.erp.integration.mapping;

import com.erp.integration.canonical.CanonicalSchema;
import com.erp.integration.canonical.CanonicalField;
import com.erp.integration.canonical.ValueConverter;
import com.erp.integration.normalize.TextNormalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class MappingApplier {

    public record AppliedRow(int rowIndex, Map<String, Object> canonical, Map<String, String> errors) {
    }

    public record MappingReport(
            List<AppliedRow> rows,
            int validCount,
            int errorCount,
            List<String> unmappedColumns,
            List<String> missingRequiredFields
    ) {
    }

    public MappingReport apply(ParsedTable table, MappingProfile profile, CanonicalSchema schema) {
        Map<String, Integer> headerIndex = headerIndex(table.headers());
        List<AppliedRow> applied = new ArrayList<>();
        int valid = 0;
        int errors = 0;
        for (List<String> rawRow : table.rows()) {
            AppliedRow row = applyRow(rawRow, profile, schema, headerIndex);
            if (row.errors().isEmpty()) {
                valid++;
            } else {
                errors++;
            }
            applied.add(row);
        }
        List<String> unmapped = table.headers().stream()
                .map(TextNormalizer::normalize)
                .filter(h -> profile.columns().stream()
                        .noneMatch(c -> h.equals(TextNormalizer.normalize(c.sourceColumn()))))
                .toList();
        List<String> missingRequired = schema.fields().stream()
                .filter(CanonicalField::required)
                .filter(f -> profile.columns().stream().noneMatch(c -> c.targetField().equals(f.name())))
                .map(CanonicalField::name)
                .toList();
        return new MappingReport(applied, valid, errors, unmapped, missingRequired);
    }

    private AppliedRow applyRow(List<String> rawRow, MappingProfile profile, CanonicalSchema schema,
                                Map<String, Integer> headerIndex) {
        Map<String, Object> canonical = new LinkedHashMap<>();
        Map<String, String> rowErrors = new LinkedHashMap<>();
        for (ColumnMapping column : profile.columns()) {
            Integer index = headerIndex.get(TextNormalizer.normalize(column.sourceColumn()));
            if (index == null) {
                continue;
            }
            String raw = index < rawRow.size() ? rawRow.get(index) : null;
            CanonicalField field = schema.field(column.targetField());
            try {
                Object value = ValueConverter.convert(raw, field.type());
                if (value != null) {
                    canonical.put(field.name(), value);
                }
            } catch (Exception exc) {
                rowErrors.put(field.name(), exc.getMessage());
            }
        }
        for (CanonicalField field : schema.fields()) {
            if (field.required() && !canonical.containsKey(field.name()) && !rowErrors.containsKey(field.name())) {
                rowErrors.put(field.name(), "required value is missing");
            }
        }
        return new AppliedRow(0, canonical, rowErrors);
    }

    private Map<String, Integer> headerIndex(List<String> headers) {
        Map<String, Integer> index = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            index.put(TextNormalizer.normalize(headers.get(i)), i);
        }
        return index;
    }

    public record ParsedTable(List<String> headers, List<List<String>> rows) {
    }
}
