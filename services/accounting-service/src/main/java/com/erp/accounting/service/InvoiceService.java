// InvoiceService: sales/purchase invoices with automatic balanced journal posting.
package com.erp.accounting.service;

import com.erp.accounting.model.Invoice;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.InvoiceRepository;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final JournalService journals;
    private final AccountService accounts;

    public InvoiceService(InvoiceRepository invoices, JournalService journals, AccountService accounts) {
        this.invoices = invoices;
        this.journals = journals;
        this.accounts = accounts;
    }

    public Invoice createSalesInvoice(String tenantId, String fiscalYearId, String partyName, LocalDate date,
                                      BigDecimal subtotal, BigDecimal tax) {
        Invoice invoice = new Invoice(tenantId, fiscalYearId, "SALES", partyName, date, subtotal, tax);
        invoice.setNumber(nextNumber(tenantId, "SALES"));
        Invoice saved = invoices.save(invoice);
        String ar = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.ACCOUNTS_RECEIVABLE).getId();
        String sales = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.SALES_REVENUE).getId();
        String taxAccount = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.TAX_PAYABLE).getId();
        JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, date,
                "sales invoice " + saved.getNumber(), "AUTO");
        entry.addLine(new JournalLine(null, ar, saved.getTotal(), null, partyName, partyName));
        entry.addLine(new JournalLine(null, sales, null, saved.getSubtotal(), null, null));
        entry.addLine(new JournalLine(null, taxAccount, null, saved.getTax(), null, null));
        JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
        saved.linkJournal(posted.getId());
        return invoices.save(saved);
    }

    public Invoice createPurchaseInvoice(String tenantId, String fiscalYearId, String partyName, LocalDate date,
                                         BigDecimal subtotal, BigDecimal tax) {
        Invoice invoice = new Invoice(tenantId, fiscalYearId, "PURCHASE", partyName, date, subtotal, tax);
        invoice.setNumber(nextNumber(tenantId, "PURCHASE"));
        Invoice saved = invoices.save(invoice);
        String ap = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.ACCOUNTS_PAYABLE).getId();
        String purchase = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.PURCHASE_EXPENSE).getId();
        String taxAccount = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.TAX_PAYABLE).getId();
        JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, date,
                "purchase invoice " + saved.getNumber(), "AUTO");
        entry.addLine(new JournalLine(null, purchase, saved.getSubtotal(), null, null, null));
        entry.addLine(new JournalLine(null, taxAccount, saved.getTax(), null, null, null));
        entry.addLine(new JournalLine(null, ap, null, saved.getTotal(), partyName, partyName));
        JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
        saved.linkJournal(posted.getId());
        return invoices.save(saved);
    }

    public Invoice get(String tenantId, String id) {
        return invoices.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("invoice not found"));
    }

    public List<Invoice> list(String tenantId) {
        return invoices.findByTenantIdOrderByDateDesc(tenantId);
    }

    public Invoice markPaid(String tenantId, String id, BigDecimal amount) {
        Invoice invoice = get(tenantId, id);
        invoice.applyPayment(amount);
        return invoices.save(invoice);
    }

    private JournalService.CreateEntryInput toInput(JournalEntry entry) {
        List<JournalService.LineInput> lines = entry.getLines().stream()
                .map(line -> new JournalService.LineInput(line.getAccountId(), line.getDebit(), line.getCredit(),
                        line.getDescription(), line.getPartyName()))
                .toList();
        return new JournalService.CreateEntryInput(entry.getTenantId(), entry.getFiscalYearId(),
                entry.getDate(), entry.getDescription(), lines);
    }

    private Long nextNumber(String tenantId, String invoiceType) {
        return invoices.findFirstByTenantIdAndInvoiceTypeOrderByNumberDesc(tenantId, invoiceType)
                .map(invoice -> invoice.getNumber() == null ? 1L : invoice.getNumber() + 1)
                .orElse(1L);
    }
}
