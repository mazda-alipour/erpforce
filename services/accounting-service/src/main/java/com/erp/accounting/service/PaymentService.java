// PaymentService: receipts and payments with automatic journal posting and invoice settlement.
package com.erp.accounting.service;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.model.Invoice;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.model.PaymentReceipt;
import com.erp.accounting.repository.BankAccountRepository;
import com.erp.accounting.repository.InvoiceRepository;
import com.erp.accounting.repository.PaymentReceiptRepository;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final PaymentReceiptRepository receipts;
    private final BankAccountRepository banks;
    private final InvoiceRepository invoices;
    private final JournalService journals;
    private final AccountService accounts;

    public PaymentService(PaymentReceiptRepository receipts, BankAccountRepository banks,
                          InvoiceRepository invoices, JournalService journals, AccountService accounts) {
        this.receipts = receipts;
        this.banks = banks;
        this.invoices = invoices;
        this.journals = journals;
        this.accounts = accounts;
    }

    public PaymentReceipt receipt(String tenantId, String fiscalYearId, LocalDate date, String partyName,
                                  BigDecimal amount, String bankAccountId, String invoiceId, String description) {
        BankAccount bank = requireBank(tenantId, bankAccountId);
        PaymentReceipt receipt = new PaymentReceipt(tenantId, fiscalYearId, "RECEIPT", date, partyName,
                amount, bankAccountId, invoiceId, description);
        receipt.setNumber(nextNumber(tenantId, "RECEIPT"));
        PaymentReceipt saved = receipts.save(receipt);
        String bankGl = bank.getGlAccountId();
        String ar = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.ACCOUNTS_RECEIVABLE).getId();
        JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, date,
                "receipt " + saved.getNumber(), "AUTO");
        entry.addLine(new JournalLine(null, bankGl, amount, null, description, null));
        entry.addLine(new JournalLine(null, ar, null, amount, partyName, partyName));
        JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
        saved.linkJournal(posted.getId());
        if (invoiceId != null) {
            Invoice invoice = invoices.findByTenantIdAndId(tenantId, invoiceId)
                    .orElseThrow(() -> new NotFoundException("invoice not found"));
            invoice.applyPayment(amount);
            invoices.save(invoice);
        }
        return receipts.save(saved);
    }

    public PaymentReceipt payment(String tenantId, String fiscalYearId, LocalDate date, String partyName,
                                  BigDecimal amount, String bankAccountId, String invoiceId, String description) {
        BankAccount bank = requireBank(tenantId, bankAccountId);
        PaymentReceipt payment = new PaymentReceipt(tenantId, fiscalYearId, "PAYMENT", date, partyName,
                amount, bankAccountId, invoiceId, description);
        payment.setNumber(nextNumber(tenantId, "PAYMENT"));
        PaymentReceipt saved = receipts.save(payment);
        String bankGl = bank.getGlAccountId();
        String ap = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.ACCOUNTS_PAYABLE).getId();
        JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, date,
                "payment " + saved.getNumber(), "AUTO");
        entry.addLine(new JournalLine(null, ap, amount, null, partyName, partyName));
        entry.addLine(new JournalLine(null, bankGl, null, amount, description, null));
        JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
        saved.linkJournal(posted.getId());
        if (invoiceId != null) {
            Invoice invoice = invoices.findByTenantIdAndId(tenantId, invoiceId)
                    .orElseThrow(() -> new NotFoundException("invoice not found"));
            invoice.applyPayment(amount);
            invoices.save(invoice);
        }
        return receipts.save(saved);
    }

    private BankAccount requireBank(String tenantId, String bankAccountId) {
        return banks.findByTenantIdAndId(tenantId, bankAccountId)
                .orElseThrow(() -> new NotFoundException("bank account not found"));
    }

    private JournalService.CreateEntryInput toInput(JournalEntry entry) {
        List<JournalService.LineInput> lines = entry.getLines().stream()
                .map(line -> new JournalService.LineInput(line.getAccountId(), line.getDebit(), line.getCredit(),
                        line.getDescription(), line.getPartyName()))
                .toList();
        return new JournalService.CreateEntryInput(entry.getTenantId(), entry.getFiscalYearId(),
                entry.getDate(), entry.getDescription(), lines);
    }

    private Long nextNumber(String tenantId, String type) {
        return receipts.findFirstByTenantIdAndTypeOrderByNumberDesc(tenantId, type)
                .map(existing -> existing.getNumber() == null ? 1L : existing.getNumber() + 1)
                .orElse(1L);
    }
}
