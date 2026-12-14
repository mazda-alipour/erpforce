// WorkflowInstance: runtime progress of a letter through a workflow definition.
package com.erp.office.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "workflow_instances")
public class WorkflowInstance {

    @Id
    private String id;

    private String tenantId;

    private String definitionId;

    private String letterId;

    private int currentStep;

    private String status;

    protected WorkflowInstance() {
    }

    public WorkflowInstance(String tenantId, String definitionId, String letterId) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.definitionId = definitionId;
        this.letterId = letterId;
        this.currentStep = 0;
        this.status = "RUNNING";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getDefinitionId() {
        return definitionId;
    }

    public String getLetterId() {
        return letterId;
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public String getStatus() {
        return status;
    }

    public boolean advance(int totalSteps) {
        if (!"RUNNING".equals(status)) {
            return false;
        }
        currentStep++;
        if (currentStep >= totalSteps) {
            status = "DONE";
        }
        return true;
    }
}
