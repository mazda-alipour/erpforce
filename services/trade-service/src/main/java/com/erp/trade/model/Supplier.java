// Supplier: purchase-side party record.
package com.erp.trade.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    private String id;

    private String tenantId;

    private String name;

    private String phone;

    private String email;

    private String nationalId;

    private String address;

    protected Supplier() {
    }

    public Supplier(String tenantId, String name, String phone, String email, String nationalId, String address) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.nationalId = nationalId;
        this.address = address;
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

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getNationalId() {
        return nationalId;
    }

    public String getAddress() {
        return address;
    }
}
