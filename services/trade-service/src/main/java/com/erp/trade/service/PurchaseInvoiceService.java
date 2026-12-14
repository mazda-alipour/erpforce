// PurchaseInvoiceService: purchase invoices whose confirmation posts accounting and stock effects.
package com.erp.trade.service;

import com.erp.trade.client.AccountClient;
import com.erp.trade.client.InventoryClient;
import com.erp.trade.model.PurchaseInvoice;
import com.erp.trade.model.PurchaseInvoiceLine;
import com.erp.trade.repository.PurchaseInvoiceRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PurchaseInvoiceService {

    private final PurchaseInvoiceRepository invoices;
    private final AccountClient accounts;
    private final InventoryClient inventory;
    private final PartyService parties;

    public PurchaseInvoiceService(PurchaseInvoiceRepository invoices, AccountClient accounts,
                                  InventoryClient inventory, PartyService parties) {
        this.invoices = invoices;
        this.accounts = accounts;
        this.inventory = inventory;
        this.parties = parties;
    }

    public PurchaseInvoice create(String tenantId, String supplierId, LocalDate date, BigDecimal tax,
                                  String warehouseId, List<PurchaseInvoiceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new BadRequestException("invoice needs at least one line");
        }
        com.erp.trade.model.Supplier supplier = parties.requireSupplier(tenantId, supplierId);
        PurchaseInvoice invoice = new PurchaseInvoice(tenantId, supplierId, supplier.getName(), date, tax, warehouseId);
        lines.forEach(invoice::addLine);
        invoice.setNumber(nextNumber(tenantId));
        return invoices.save(invoice);
    }

    public PurchaseInvoice confirm(String tenantId, String fiscalYearId, String id) {
        PurchaseInvoice invoice = get(tenantId, id);
        if ("CONFIRMED".equals(invoice.getStatus())) {
            throw new BadRequestException("invoice already confirmed");
        }
        try {
            if (invoice.getWarehouseId() != null) {
                for (PurchaseInvoiceLine line : invoice.getLines()) {
                    inventory.stockIn(line.getProductId(), invoice.getWarehouseId(), line.getQuantity(), invoice.getId());
                }
            }
            accounts.createPurchaseInvoice(fiscalYearId, invoice.getSupplierName(), invoice.getDate(),
                    invoice.subtotal(), invoice.getTax());
            invoice.confirm();
        } catch (Exception exc) {
            invoice.markEffectsFailed(exc.getMessage());
            invoices.save(invoice);
            throw new BadRequestException("confirming failed: " + exc.getMessage());
        }
        return invoices.save(invoice);
    }

    public PurchaseInvoice get(String tenantId, String id) {
        return invoices.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("purchase invoice not found"));
    }

    public List<PurchaseInvoice> list(String tenantId) {
        return invoices.findByTenantIdOrderByDateDesc(tenantId);
    }

    private Long nextNumber(String tenantId) {
        return invoices.findFirstByTenantIdOrderByNumberDesc(tenantId)
                .map(invoice -> invoice.getNumber() == null ? 1L : invoice.getNumber() + 1)
                .orElse(1L);
    }
}
