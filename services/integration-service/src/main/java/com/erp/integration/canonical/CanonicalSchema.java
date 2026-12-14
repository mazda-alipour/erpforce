// CanonicalSchema: the typed field list of one entity type.
package com.erp.integration.canonical;

import java.util.List;

public record CanonicalSchema(EntityType entityType, List<CanonicalField> fields) {

    public CanonicalField field(String name) {
        return fields.stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new com.erp.shared.exception.BadRequestException(
                        "unknown canonical field '" + name + "' for " + entityType));
    }

    public boolean hasField(String name) {
        return fields.stream().anyMatch(f -> f.name().equals(name));
    }
}
