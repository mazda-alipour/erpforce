// MappingProfile: how one source file layout maps onto one canonical entity type.
package com.erp.integration.mapping;

import com.erp.integration.canonical.EntityType;
import java.util.List;

public record MappingProfile(
        String code,
        String displayName,
        EntityType entityType,
        String sheetName,
        List<ColumnMapping> columns
) {
}
