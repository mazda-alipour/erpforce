// Lead: prospective customer with a qualification lifecycle.
package com.erp.crm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "leads")
public class Lead {

    @Id
    private String id;

    private String tenantId;

    private String name;

    private String source;

    private String phone;

    private String status;

    protected Lead() {
    }

    public Lead(String tenantId, String name, String source, String phone) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
        this.source = source;
        this.phone = phone;
        this.status = "NEW";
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

    public String getSource() {
        return source;
    }

    public String getPhone() {
        return phone;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
