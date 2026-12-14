// SalesInvoiceService: sales invoices whose confirmation posts accounting and stock effects.
package com.erp.trade.service;

import com.erp.trade.client.AccountClient;
import com.erp.trade.client.InventoryClient;
import com.erp.trade.model.SalesInvoice;
import com.erp.trade.model.SalesInvoiceLine;
import com.erp.trade.repository.SalesInvoiceRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SalesInvoiceService {

    private final SalesInvoiceRepository invoices;
    private final AccountClient accounts;
    private final InventoryClient inventory;
    private final com.erp.trade.service.PartyService parties;

    public SalesInvoiceService(SalesInvoiceRepository invoices, AccountClient accounts,
                               InventoryClient inventory, com.erp.trade.service.PartyService parties) {
        this.invoices = invoices;
        this.accounts = accounts;
        this.inventory = inventory;
        this.parties = parties;
    }

    public SalesInvoice create(String tenantId, String customerId, LocalDate date, BigDecimal tax,
                               String warehouseId, List<SalesInvoiceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new BadRequestException("invoice needs at least one line");
        }
        com.erp.trade.model.Customer customer = parties.requireCustomer(tenantId, customerId);
        SalesInvoice invoice = new SalesInvoice(tenantId, customerId, customer.getName(), date, tax, warehouseId);
        lines.forEach(invoice::addLine);
        invoice.setNumber(nextNumber(tenantId));
        return invoices.save(invoice);
    }

    public SalesInvoice confirm(String tenantId, String fiscalYearId, String id) {
        SalesInvoice invoice = get(tenantId, id);
        if ("CONFIRMED".equals(invoice.getStatus())) {
            throw new BadRequestException("invoice already confirmed");
        }
        try {
            if (invoice.getWarehouseId() != null) {
                for (SalesInvoiceLine line : invoice.getLines()) {
                    inventory.stockOut(line.getProductId(), invoice.getWarehouseId(), line.getQuantity(), invoice.getId());
                }
            }
            accounts.createSalesInvoice(fiscalYearId, invoice.getCustomerName(), invoice.getDate(),
                    invoice.subtotal(), invoice.getTax());
            invoice.confirm();
        } catch (Exception exc) {
            invoice.markEffectsFailed(exc.getMessage());
            invoices.save(invoice);
            throw new BadRequestException("confirming failed: " + exc.getMessage());
        }
        return invoices.save(invoice);
    }

    public SalesInvoice get(String tenantId, String id) {
        return invoices.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("sales invoice not found"));
    }

    public List<SalesInvoice> list(String tenantId) {
        return invoices.findByTenantIdOrderByDateDesc(tenantId);
    }

    private Long nextNumber(String tenantId) {
        return invoices.findFirstByTenantIdOrderByNumberDesc(tenantId)
                .map(invoice -> invoice.getNumber() == null ? 1L : invoice.getNumber() + 1)
                .orElse(1L);
    }
}
