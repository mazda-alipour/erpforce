// JournalService: creates draft entries, validates balance and posts with per-year numbering.
package com.erp.accounting.service;

import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.AccountRepository;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.repository.JournalLineRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class JournalService {

    private final JournalEntryRepository entries;
    private final JournalLineRepository lines;
    private final AccountRepository accounts;
    private final com.erp.accounting.repository.FiscalYearRepository fiscalYears;

    public JournalService(JournalEntryRepository entries, JournalLineRepository lines,
                          AccountRepository accounts, com.erp.accounting.repository.FiscalYearRepository fiscalYears) {
        this.entries = entries;
        this.lines = lines;
        this.accounts = accounts;
        this.fiscalYears = fiscalYears;
    }

    public record LineInput(String accountId, BigDecimal debit, BigDecimal credit, String description, String partyName) {
    }

    public record CreateEntryInput(String tenantId, String fiscalYearId, LocalDate date,
                                   String description, List<LineInput> lines) {
    }

    public JournalEntry createDraft(CreateEntryInput input) {
        return saveEntry(input, "MANUAL");
    }

    public JournalEntry saveAuto(CreateEntryInput input) {
        return saveEntry(input, "AUTO");
    }

    private JournalEntry saveEntry(CreateEntryInput input, String source) {
        requireFiscalYearOpen(input.tenantId(), input.fiscalYearId());
        requireDateInYear(input.fiscalYearId(), input.date());
        JournalEntry entry = new JournalEntry(input.tenantId(), input.fiscalYearId(), input.date(),
                input.description(), source);
        for (LineInput line : input.lines()) {
            requireAccountInTenant(input.tenantId(), line.accountId());
            entry.addLine(new JournalLine(null, line.accountId(), line.debit(), line.credit(),
                    line.description(), line.partyName()));
        }
        requireBalanced(entry);
        return entries.save(entry);
    }

    public JournalEntry post(String tenantId, String entryId) {
        JournalEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new NotFoundException("journal entry not found"));
        if (!entry.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("entry belongs to another tenant");
        }
        return post(entry);
    }

    public JournalEntry post(String tenantId, JournalEntry entry) {
        if (!entry.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("entry belongs to another tenant");
        }
        return post(entry);
    }

    public JournalEntry post(JournalEntry entry) {
        if ("POSTED".equals(entry.getStatus())) {
            throw new BadRequestException("entry already posted");
        }
        requireBalanced(entry);
        entry.post(nextNumber(entry.getTenantId(), entry.getFiscalYearId()));
        JournalEntry saved = entries.save(entry);
        for (JournalLine line : saved.getLines()) {
            lines.save(line);
        }
        return saved;
    }

    public JournalEntry get(String tenantId, String entryId) {
        JournalEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new NotFoundException("journal entry not found"));
        if (!entry.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("entry belongs to another tenant");
        }
        return entry;
    }

    public List<JournalEntry> list(String tenantId, String fiscalYearId) {
        return entries.findByTenantIdAndFiscalYearIdOrderByDateAscNumberAsc(tenantId, fiscalYearId);
    }

    private void requireBalanced(JournalEntry entry) {
        BigDecimal debits = entry.getLines().stream().map(JournalLine::getDebit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = entry.getLines().stream().map(JournalLine::getCredit).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (debits.compareTo(credits) != 0) {
            throw new BadRequestException("journal entry is not balanced: debit " + debits + " vs credit " + credits);
        }
        if (debits.compareTo(BigDecimal.ZERO) == 0) {
            throw new BadRequestException("journal entry has no amounts");
        }
    }

    private Long nextNumber(String tenantId, String fiscalYearId) {
        return entries.findFirstByTenantIdAndFiscalYearIdOrderByNumberDesc(tenantId, fiscalYearId)
                .map(entry -> entry.getNumber() == null ? 1L : entry.getNumber() + 1)
                .orElse(1L);
    }

    private void requireAccountInTenant(String tenantId, String accountId) {
        accounts.findByTenantIdAndId(tenantId, accountId)
                .orElseThrow(() -> new NotFoundException("account " + accountId + " not found"));
    }

    private void requireFiscalYearOpen(String tenantId, String fiscalYearId) {
        var fiscalYear = fiscalYears.findById(fiscalYearId)
                .orElseThrow(() -> new NotFoundException("fiscal year not found"));
        if (!fiscalYear.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("fiscal year belongs to another tenant");
        }
        if (!"OPEN".equals(fiscalYear.getStatus())) {
            throw new BadRequestException("fiscal year is closed");
        }
    }

    private void requireDateInYear(String fiscalYearId, LocalDate date) {
        var fiscalYear = fiscalYears.findById(fiscalYearId).orElseThrow();
        if (!fiscalYear.contains(date)) {
            throw new BadRequestException("date outside fiscal year range");
        }
    }
}
