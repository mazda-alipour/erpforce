// Opportunity: sales pipeline deal with amount and stage.
package com.erp.crm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "opportunities")
public class Opportunity {

    @Id
    private String id;

    private String tenantId;

    private String name;

    private String leadId;

    private BigDecimal amount;

    private String stage;

    protected Opportunity() {
    }

    public Opportunity(String tenantId, String name, String leadId, BigDecimal amount) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
        this.leadId = leadId;
        this.amount = amount;
        this.stage = "NEW";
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

    public String getLeadId() {
        return leadId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }
}
