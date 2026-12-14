// ImportAdapter: plugin interface every import source implements (detect, parse, map, validate, report).
package com.erp.integration.adapter;

import com.erp.integration.mapping.MappingApplier;
import com.erp.integration.parse.ParsedSheet;

public interface ImportAdapter {

    String code();

    String displayName();

    boolean detect(String filename, ParsedSheet sheet);

    default MappingApplier.MappingReport mapAndValidate(MappingApplier.ParsedTable table,
                                                        com.erp.integration.mapping.MappingProfile profile,
                                                        com.erp.integration.canonical.CanonicalSchema schema) {
        return new com.erp.integration.mapping.MappingApplier().apply(table, profile, schema);
    }
}
