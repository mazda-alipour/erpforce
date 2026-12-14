// ImportService: end-to-end pipeline - detect, parse, stage, map, validate, preview, commit.
package com.erp.integration.pipeline;

import com.erp.integration.adapter.AdapterRegistry;
import com.erp.integration.adapter.ImportAdapter;
import com.erp.integration.canonical.CanonicalSchema;
import com.erp.integration.canonical.CanonicalSchemas;
import com.erp.integration.canonical.EntityType;
import com.erp.integration.mapping.ColumnMapping;
import com.erp.integration.mapping.MappingApplier;
import com.erp.integration.mapping.MappingProfile;
import com.erp.integration.parse.ParserRegistry;
import com.erp.integration.parse.ParsedSheet;
import com.erp.integration.staging.ImportSessionDocument;
import com.erp.integration.staging.ImportSessionRepository;
import com.erp.integration.staging.StagedRowDocument;
import com.erp.integration.staging.StagedRowRepository;
import com.erp.shared.exception.ConflictException;
import com.erp.shared.exception.NotFoundException;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ImportService {

    private final ParserRegistry parsers;
    private final AdapterRegistry adapters;
    private final SinkRegistry sinks;
    private final ImportSessionRepository sessions;
    private final StagedRowRepository rows;

    public ImportService(ParserRegistry parsers, AdapterRegistry adapters, SinkRegistry sinks,
                         ImportSessionRepository sessions, StagedRowRepository rows) {
        this.parsers = parsers;
        this.adapters = adapters;
        this.sinks = sinks;
        this.sessions = sessions;
        this.rows = rows;
    }

    public ImportSessionDocument createSession(String tenantId, String filename, byte[] content, String adapterCode) {
        List<ParsedSheet> sheets = parsers.parse(new ByteArrayInputStream(content), filename);
        ParsedSheet sheet = sheets.get(0);
        ImportAdapter adapter = adapterCode != null
                ? adapters.byCode(adapterCode).orElseThrow(
                        () -> new NotFoundException("adapter " + adapterCode + " not found"))
                : adapters.detect(filename, sheet).orElseThrow(
                        () -> new NotFoundException("no adapter detected for " + filename));
        ImportSessionDocument session = new ImportSessionDocument(
                tenantId, filename, adapter.code(), sheet.name(), sheet.rows().size());
        sessions.save(session);
        int index = 0;
        for (List<String> raw : sheet.rows()) {
            Map<String, String> rawMap = new LinkedHashMap<>();
            for (int c = 0; c < sheet.headers().size() && c < raw.size(); c++) {
                rawMap.put(sheet.headers().get(c), raw.get(c));
            }
            rows.save(new StagedRowDocument(session.getId(), index++, rawMap));
        }
        return session;
    }

    public ImportSessionDocument applyMapping(String sessionId, String tenantId, MappingProfile profile) {
        ImportSessionDocument session = requireSession(sessionId, tenantId);
        CanonicalSchema schema = CanonicalSchemas.forType(profile.entityType());
        ParsedTable table = loadTable(sessionId);
        MappingApplier applier = new MappingApplier();
        MappingApplier.MappingReport report = applier.apply(toApplierTable(table), profile, schema);
        List<StagedRowDocument> staged = rows.findBySessionIdOrderByRowIndex(sessionId);
        for (int i = 0; i < staged.size() && i < report.rows().size(); i++) {
            StagedRowDocument row = staged.get(i);
            var applied = report.rows().get(i);
            row.setCanonical(applied.canonical(), applied.errors());
            rows.save(row);
        }
        session.setEntityType(profile.entityType().name());
        session.setMappingProfile(toMap(profile));
        session.setCounts(report.validCount(), report.errorCount());
        session.setStatus(report.errorCount() == 0 ? "MAPPED" : "MAPPED_WITH_ERRORS");
        return sessions.save(session);
    }

    public ValidationReport validate(String sessionId, String tenantId) {
        ImportSessionDocument session = requireSession(sessionId, tenantId);
        List<StagedRowDocument> staged = rows.findBySessionIdOrderByRowIndex(sessionId);
        int valid = 0;
        int invalid = 0;
        List<RowError> sample = new ArrayList<>();
        for (StagedRowDocument row : staged) {
            if (row.getCanonical() == null) {
                invalid++;
                if (sample.size() < 20) {
                    sample.add(new RowError(row.getRowIndex(), Map.of("mapping", "row not mapped yet")));
                }
            } else if (row.getErrors() == null || row.getErrors().isEmpty()) {
                valid++;
            } else {
                invalid++;
                if (sample.size() < 20) {
                    sample.add(new RowError(row.getRowIndex(), row.getErrors()));
                }
            }
        }
        return new ValidationReport(session.getId(), staged.size(), valid, invalid, sample);
    }

    public List<Map<String, Object>> preview(String sessionId, String tenantId, int limit) {
        requireSession(sessionId, tenantId);
        List<StagedRowDocument> staged = rows.findBySessionIdOrderByRowIndex(sessionId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < staged.size() && i < limit; i++) {
            StagedRowDocument row = staged.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rowIndex", row.getRowIndex());
            item.put("raw", row.getRaw());
            item.put("canonical", row.getCanonical());
            item.put("errors", row.getErrors());
            result.add(item);
        }
        return result;
    }

    public CommitReport commit(String sessionId, String tenantId, String bearerToken) {
        ImportSessionDocument session = requireSession(sessionId, tenantId);
        if (session.getEntityType() == null) {
            throw new ConflictException("session has no mapping applied yet");
        }
        EntityType entityType = EntityType.valueOf(session.getEntityType());
        CommitSink sink = sinks.forType(entityType).orElseThrow(
                () -> new ConflictException("no target service registered yet for " + entityType));
        List<StagedRowDocument> staged = rows.findBySessionIdOrderByRowIndex(sessionId);
        int committed = 0;
        int failed = 0;
        List<RowError> failures = new ArrayList<>();
        for (StagedRowDocument row : staged) {
            if (row.getCanonical() == null || (row.getErrors() != null && !row.getErrors().isEmpty())) {
                continue;
            }
            CommitOutcome outcome = sink.commitRow(tenantId, row.getCanonical(), bearerToken);
            if (outcome.success()) {
                row.setStatus("COMMITTED");
                committed++;
            } else {
                failed++;
                row.setStatus("COMMIT_FAILED");
                failures.add(new RowError(row.getRowIndex(), Map.of("commit", outcome.error())));
            }
            rows.save(row);
        }
        session.setStatus(failed == 0 ? "COMMITTED" : "PARTIALLY_COMMITTED");
        session.setCounts(committed, session.getTotalRows() - committed);
        sessions.save(session);
        return new CommitReport(sessionId, committed, failed, failures);
    }

    public List<ImportSessionDocument> history(String tenantId) {
        return sessions.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    public ImportSessionDocument requireSession(String sessionId, String tenantId) {
        return sessions.findByIdAndTenantId(sessionId, tenantId)
                .orElseThrow(() -> new NotFoundException("import session not found"));
    }

    private ParsedTable loadTable(String sessionId) {
        List<StagedRowDocument> staged = rows.findBySessionIdOrderByRowIndex(sessionId);
        List<String> headers = staged.isEmpty() ? List.of() : List.copyOf(staged.get(0).getRaw().keySet());
        List<List<String>> tableRows = staged.stream()
                .map(row -> headers.stream().map(h -> row.getRaw().get(h)).toList())
                .toList();
        return new ParsedTable(headers, tableRows);
    }

    private MappingApplier.ParsedTable toApplierTable(ParsedTable table) {
        return new MappingApplier.ParsedTable(table.headers(), table.rows());
    }

    private Map<String, Object> toMap(MappingProfile profile) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", profile.code());
        map.put("entityType", profile.entityType().name());
        map.put("columns", profile.columns().stream()
                .map(c -> Map.of("sourceColumn", c.sourceColumn(), "targetField", c.targetField()))
                .toList());
        return map;
    }

    public record ParsedTable(List<String> headers, List<List<String>> rows) {
    }

    public record RowError(int rowIndex, Map<String, String> errors) {
    }

    public record ValidationReport(String sessionId, int total, int valid, int invalid, List<RowError> errorSample) {
    }

    public record CommitReport(String sessionId, int committed, int failed, List<RowError> failures) {
    }

    public record ColumnMappingDto(String sourceColumn, String targetField) {
        public ColumnMapping toDomain() {
            return new ColumnMapping(sourceColumn, targetField);
        }
    }
}
