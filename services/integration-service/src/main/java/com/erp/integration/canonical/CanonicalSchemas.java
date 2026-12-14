// CanonicalSchemas: registry of minimal import schemas per entity type; extended by later phases.
package com.erp.integration.canonical;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CanonicalSchemas {

    private static final Map<EntityType, CanonicalSchema> SCHEMAS = new EnumMap<>(EntityType.class);

    static {
        SCHEMAS.put(EntityType.PRODUCT, new CanonicalSchema(EntityType.PRODUCT, List.of(
                new CanonicalField("sku", FieldType.TEXT, true),
                new CanonicalField("name", FieldType.TEXT, true),
                new CanonicalField("barcode", FieldType.TEXT, false),
                new CanonicalField("unit", FieldType.TEXT, false),
                new CanonicalField("sale_price", FieldType.DECIMAL, false),
                new CanonicalField("stock", FieldType.INTEGER, false)
        )));
        SCHEMAS.put(EntityType.CUSTOMER, new CanonicalSchema(EntityType.CUSTOMER, List.of(
                new CanonicalField("name", FieldType.TEXT, true),
                new CanonicalField("phone", FieldType.TEXT, false),
                new CanonicalField("email", FieldType.TEXT, false),
                new CanonicalField("national_id", FieldType.TEXT, false),
                new CanonicalField("address", FieldType.TEXT, false)
        )));
        SCHEMAS.put(EntityType.SUPPLIER, new CanonicalSchema(EntityType.SUPPLIER, List.of(
                new CanonicalField("name", FieldType.TEXT, true),
                new CanonicalField("phone", FieldType.TEXT, false),
                new CanonicalField("email", FieldType.TEXT, false),
                new CanonicalField("national_id", FieldType.TEXT, false),
                new CanonicalField("address", FieldType.TEXT, false)
        )));
        SCHEMAS.put(EntityType.EMPLOYEE, new CanonicalSchema(EntityType.EMPLOYEE, List.of(
                new CanonicalField("full_name", FieldType.TEXT, true),
                new CanonicalField("national_id", FieldType.TEXT, false),
                new CanonicalField("phone", FieldType.TEXT, false),
                new CanonicalField("hire_date", FieldType.DATE, false)
        )));
        SCHEMAS.put(EntityType.CONTACT, new CanonicalSchema(EntityType.CONTACT, List.of(
                new CanonicalField("full_name", FieldType.TEXT, true),
                new CanonicalField("phone", FieldType.TEXT, false),
                new CanonicalField("email", FieldType.TEXT, false)
        )));
    }

    private CanonicalSchemas() {
    }

    public static CanonicalSchema forType(EntityType entityType) {
        CanonicalSchema schema = SCHEMAS.get(entityType);
        if (schema == null) {
            throw new com.erp.shared.exception.BadRequestException("no canonical schema for " + entityType);
        }
        return schema;
    }
}
