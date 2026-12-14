// Plan: a subscription tier of the platform itself.
package com.erp.billing.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "plans")
public class Plan {

    @Id
    private String id;

    @Column(unique = true)
    private String code;

    private String name;

    private BigDecimal monthlyPrice;

    @ElementCollection(fetch = jakarta.persistence.FetchType.EAGER)
    @CollectionTable(name = "plan_features", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "feature")
    private Set<String> features = new LinkedHashSet<>();

    protected Plan() {
    }

    public Plan(String code, String name, BigDecimal monthlyPrice, Set<String> features) {
        this.id = UUID.randomUUID().toString();
        this.code = code;
        this.name = name;
        this.monthlyPrice = monthlyPrice;
        this.features = new LinkedHashSet<>(features);
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public Set<String> getFeatures() {
        return features;
    }
}
