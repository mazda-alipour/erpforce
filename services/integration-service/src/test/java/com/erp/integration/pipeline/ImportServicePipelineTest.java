// ImportServicePipelineTest: full create-mapping-validate-commit flow against mocked Mongo repositories.
package com.erp.integration.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.erp.integration.canonical.EntityType;
import com.erp.integration.mapping.ColumnMapping;
import com.erp.integration.mapping.MappingProfile;
import com.erp.integration.parse.CsvTabularParser;
import com.erp.integration.parse.ExcelTabularParser;
import com.erp.integration.staging.ImportSessionDocument;
import com.erp.integration.staging.ImportSessionRepository;
import com.erp.integration.staging.StagedRowDocument;
import com.erp.integration.staging.StagedRowRepository;
import com.erp.shared.exception.ConflictException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ImportServicePipelineTest {

    private ImportSessionRepository sessions;
    private StagedRowRepository rows;
    private ImportService service;
    private StubCustomerSink sink;

    static class StubCustomerSink implements CommitSink {
        List<String> committed = new ArrayList<>();

        @Override
        public EntityType entityType() {
            return EntityType.CUSTOMER;
        }

        @Override
        public CommitOutcome commitRow(String tenantId, java.util.Map<String, Object> canonical, String bearerToken) {
            committed.add(String.valueOf(canonical.get("name")));
            return CommitOutcome.ok("c-" + committed.size());
        }
    }

    @BeforeEach
    void setUp() {
        sessions = mock(ImportSessionRepository.class);
        rows = mock(StagedRowRepository.class);
        when(sessions.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(rows.save(any())).thenAnswer(inv -> inv.getArgument(0));
        sink = new StubCustomerSink();
        service = new ImportService(
                new com.erp.integration.parse.ParserRegistry(List.of(new CsvTabularParser(), new ExcelTabularParser())),
                new com.erp.integration.adapter.AdapterRegistry(
                        List.of(new com.erp.integration.adapter.GenericCsvAdapter(),
                                new com.erp.integration.adapter.GenericExcelAdapter())),
                new SinkRegistry(List.of(sink)),
                sessions, rows);
    }

    private String csv() {
        return "نام,موبايل,ايميل\nعلي,۰۹۱۲,a@b.com\nمریم,۰۹۱۳,b@b.com\n";
    }

    private java.util.Map<String, List<StagedRowDocument>> stagedCache = new java.util.HashMap<>();

    private void wireSessionLookup(ImportSessionDocument session) {
        when(sessions.findByIdAndTenantId(session.getId(), "tenant-1")).thenReturn(Optional.of(session));
        when(rows.findBySessionIdOrderByRowIndex(session.getId()))
                .thenAnswer(inv -> stagedCache.computeIfAbsent(session.getId(), id -> stageRowsFor(session)));
    }

    private List<StagedRowDocument> stageRowsFor(ImportSessionDocument session) {
        List<StagedRowDocument> staged = new ArrayList<>();
        String[] lines = csv().split("\n");
        String[] headers = lines[0].split(",");
        for (int i = 1; i < lines.length; i++) {
            String[] values = lines[i].split(",");
            java.util.Map<String, String> raw = new java.util.LinkedHashMap<>();
            for (int c = 0; c < headers.length; c++) {
                raw.put(headers[c], values[c]);
            }
            StagedRowDocument row = new StagedRowDocument(session.getId(), i - 1, raw);
            staged.add(row);
        }
        return staged;
    }

    @Test
    void createSessionDetectsCsvAdapterAndStagesRows() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        assertThat(session.getAdapterCode()).isEqualTo("generic_csv");
        assertThat(session.getTotalRows()).isEqualTo(2);
        assertThat(session.getStatus()).isEqualTo("PARSED");
    }

    @Test
    void applyMappingProducesCanonicalRowsAndCounts() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        wireSessionLookup(session);
        MappingProfile profile = new MappingProfile("p", "p", EntityType.CUSTOMER, null, List.of(
                new ColumnMapping("نام", "name"),
                new ColumnMapping("موبايل", "phone"),
                new ColumnMapping("ايميل", "email")));
        ImportSessionDocument mapped = service.applyMapping(session.getId(), "tenant-1", profile);
        assertThat(mapped.getValidRows()).isEqualTo(2);
        assertThat(mapped.getStatus()).isEqualTo("MAPPED");
        assertThat(mapped.getEntityType()).isEqualTo("CUSTOMER");
    }

    @Test
    void validateReportsZeroErrorsForCleanFile() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        wireSessionLookup(session);
        service.applyMapping(session.getId(), "tenant-1", new MappingProfile("p", "p", EntityType.CUSTOMER, null,
                List.of(new ColumnMapping("نام", "name"), new ColumnMapping("موبايل", "phone"))));
        ImportService.ValidationReport report = service.validate(session.getId(), "tenant-1");
        assertThat(report.invalid()).isEqualTo(0);
        assertThat(report.valid()).isEqualTo(2);
    }

    @Test
    void commitDeliversMappedRowsToRegisteredSink() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        wireSessionLookup(session);
        service.applyMapping(session.getId(), "tenant-1", new MappingProfile("p", "p", EntityType.CUSTOMER, null,
                List.of(new ColumnMapping("نام", "name"), new ColumnMapping("موبايل", "phone"))));
        ImportService.CommitReport report = service.commit(session.getId(), "tenant-1", "Bearer token");
        assertThat(report.committed()).isEqualTo(2);
        assertThat(report.failed()).isEqualTo(0);
        assertThat(sink.committed).containsExactly("علی", "مریم");
    }

    @Test
    void commitWithoutSinkReportsConflict() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        wireSessionLookup(session);
        ImportService service2 = new ImportService(
                new com.erp.integration.parse.ParserRegistry(List.of(new CsvTabularParser())),
                new com.erp.integration.adapter.AdapterRegistry(List.of(new com.erp.integration.adapter.GenericCsvAdapter())),
                new SinkRegistry(List.of()), sessions, rows);
        service2.applyMapping(session.getId(), "tenant-1", new MappingProfile("p", "p", EntityType.CUSTOMER, null,
                List.of(new ColumnMapping("نام", "name"))));
        assertThatThrownBy(() -> service2.commit(session.getId(), "tenant-1", null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void commitWithoutMappingIsRejected() {
        ImportSessionDocument session = service.createSession("tenant-1", "customers.csv",
                csv().getBytes(StandardCharsets.UTF_8), null);
        wireSessionLookup(session);
        assertThatThrownBy(() -> service.commit(session.getId(), "tenant-1", null))
                .isInstanceOf(ConflictException.class);
    }
}
