// CanonicalField: one typed field of a canonical entity schema.
package com.erp.integration.canonical;

public record CanonicalField(String name, FieldType type, boolean required) {
}
