// StagedRowDocument: one staged row with raw cells, canonical projection and row errors (MongoDB).
package com.erp.integration.staging;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "import_rows")
public class StagedRowDocument {

    @Id
    private String id;

    private String sessionId;

    private int rowIndex;

    private Map<String, String> raw;

    private Map<String, Object> canonical;

    private Map<String, String> errors;

    private String status;

    public StagedRowDocument(String sessionId, int rowIndex, Map<String, String> raw) {
        this.sessionId = sessionId;
        this.rowIndex = rowIndex;
        this.raw = raw;
        this.errors = new LinkedHashMap<>();
        this.status = "NEW";
    }

    public String getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public int getRowIndex() {
        return rowIndex;
    }

    public Map<String, String> getRaw() {
        return raw;
    }

    public Map<String, Object> getCanonical() {
        return canonical;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public String getStatus() {
        return status;
    }

    public void setCanonical(Map<String, Object> canonical, Map<String, String> errors) {
        this.canonical = canonical;
        this.errors = errors;
        this.status = errors == null || errors.isEmpty() ? "MAPPED" : "ERROR";
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
