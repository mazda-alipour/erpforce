// MappingApplierTest: header matching with normalization, required checks and unmapped column report.
package com.erp.integration.mapping;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.integration.canonical.CanonicalSchemas;
import com.erp.integration.canonical.EntityType;
import java.util.List;
import org.junit.jupiter.api.Test;

class MappingApplierTest {

    private final MappingApplier applier = new MappingApplier();

    private MappingProfile customerProfile() {
        return new MappingProfile("p", "p", EntityType.CUSTOMER, null, List.of(
                new ColumnMapping("نام", "name"),
                new ColumnMapping("موبايل", "phone"),
                new ColumnMapping("ايميل", "email")
        ));
    }

    @Test
    void mapsRowsWithArabicPersianHeaderVariants() {
        var report = applier.apply(
                new MappingApplier.ParsedTable(List.of("نام", "موبايل", "ايميل"),
                        List.of(List.of("علي", "۰۹۱۲", "a@b.com"))),
                customerProfile(),
                CanonicalSchemas.forType(EntityType.CUSTOMER));
        assertThat(report.validCount()).isEqualTo(1);
        assertThat(report.rows().get(0).canonical())
                .containsEntry("name", "علی")
                .containsEntry("phone", "0912");
    }

    @Test
    void rowsWithErrorsAreCountedAndExplained() {
        var report = applier.apply(
                new MappingApplier.ParsedTable(List.of("نام", "موبايل", "ايميل"),
                        List.of(List.of("", "۰۹۱۲", "x"))),
                customerProfile(),
                CanonicalSchemas.forType(EntityType.CUSTOMER));
        assertThat(report.errorCount()).isEqualTo(1);
        assertThat(report.rows().get(0).errors()).containsEntry("name", "required value is missing");
    }

    @Test
    void unmappedFileColumnsAreReported() {
        var report = applier.apply(
                new MappingApplier.ParsedTable(List.of("نام", "موبايل", "ايميل", "ساير"),
                        List.of(List.of("a", "b", "c", "d"))),
                customerProfile(),
                CanonicalSchemas.forType(EntityType.CUSTOMER));
        assertThat(report.unmappedColumns()).containsExactly("سایر");
    }

    @Test
    void missingRequiredMappingIsReported() {
        MappingProfile partial = new MappingProfile("p", "p", EntityType.CUSTOMER, null,
                List.of(new ColumnMapping("موبايل", "phone")));
        var report = applier.apply(
                new MappingApplier.ParsedTable(List.of("موبايل"), List.of(List.of("0912"))),
                partial,
                CanonicalSchemas.forType(EntityType.CUSTOMER));
        assertThat(report.missingRequiredFields()).containsExactly("name");
    }

    @Test
    void typeErrorsAreAttachedToFields() {
        MappingProfile productProfile = new MappingProfile("p", "p", EntityType.PRODUCT, null,
                List.of(new ColumnMapping("کد", "sku"), new ColumnMapping("نام", "name"),
                        new ColumnMapping("قیمت", "sale_price")));
        var report = applier.apply(
                new MappingApplier.ParsedTable(List.of("کد", "نام", "قیمت"),
                        List.of(List.of("A-1", "گوشی", "نه-عدد-نیست"))),
                productProfile,
                CanonicalSchemas.forType(EntityType.PRODUCT));
        assertThat(report.rows().get(0).errors()).containsKey("sale_price");
    }
}
