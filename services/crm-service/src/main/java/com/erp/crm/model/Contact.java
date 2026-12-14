// Contact: CRM contact person.
package com.erp.crm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "contacts")
public class Contact {

    @Id
    private String id;

    private String tenantId;

    private String fullName;

    private String company;

    private String phone;

    private String email;

    protected Contact() {
    }

    public Contact(String tenantId, String fullName, String company, String phone, String email) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.fullName = fullName;
        this.company = company;
        this.phone = phone;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getCompany() {
        return company;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }
}
