// WorkflowDefinition: ordered step names for a simple office workflow.
package com.erp.office.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "workflow_definitions")
public class WorkflowDefinition {

    @Id
    private String id;

    private String tenantId;

    private String name;

    private List<String> steps = new ArrayList<>();

    protected WorkflowDefinition() {
    }

    public WorkflowDefinition(String tenantId, String name, List<String> steps) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
        this.steps = new ArrayList<>(steps);
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public List<String> getSteps() {
        return steps;
    }
}
