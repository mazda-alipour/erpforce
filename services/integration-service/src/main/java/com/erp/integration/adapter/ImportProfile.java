// ImportProfile: Jackson-mapped mapping profile resource for one named software product.
package com.erp.integration.adapter;

import com.erp.integration.mapping.ColumnMapping;
import com.erp.integration.mapping.MappingProfile;
import java.util.List;

public record ImportProfile(
        String code,
        String displayName,
        String entityType,
        List<String> filenameHints,
        List<String> headerHints,
        List<ColumnSpec> columns
) {

    public record ColumnSpec(String sourceColumn, String targetField) {
    }

    public MappingProfile toMappingProfile() {
        List<ColumnMapping> mappings = columns.stream()
                .map(column -> new ColumnMapping(column.sourceColumn(), column.targetField()))
                .toList();
        return new MappingProfile(code, displayName,
                com.erp.integration.canonical.EntityType.valueOf(entityType), null, mappings);
    }
}
