// ColumnMapping: one source column of the file mapped to one canonical field.
package com.erp.integration.mapping;

public record ColumnMapping(String sourceColumn, String targetField) {
}
