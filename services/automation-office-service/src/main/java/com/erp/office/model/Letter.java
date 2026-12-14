// Letter: registered incoming/outgoing/internal office document.
package com.erp.office.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "letters")
public class Letter {

    @Id
    private String id;

    private String tenantId;

    private Long number;

    private String title;

    private String body;

    private String direction;

    private String status;

    private LocalDate date;

    protected Letter() {
    }

    public Letter(String tenantId, String title, String body, String direction, LocalDate date) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.title = title;
        this.body = body;
        this.direction = direction;
        this.date = date;
        this.status = "REGISTERED";
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public Long getNumber() {
        return number;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getDirection() {
        return direction;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setNumber(Long number) {
        this.number = number;
    }

    public void send() {
        this.status = "SENT";
    }

    public void archive() {
        this.status = "ARCHIVED";
    }
}
