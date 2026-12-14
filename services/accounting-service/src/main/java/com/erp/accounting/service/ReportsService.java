// ReportsService: trial balance, general ledger and party subsidiary ledgers from posted entries.
package com.erp.accounting.service;

import com.erp.accounting.model.Account;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.JournalEntryRepository;
import com.erp.accounting.repository.JournalLineRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ReportsService {

    private final JournalEntryRepository entries;
    private final JournalLineRepository lines;
    private final AccountService accounts;

    public ReportsService(JournalEntryRepository entries, JournalLineRepository lines, AccountService accounts) {
        this.entries = entries;
        this.lines = lines;
        this.accounts = accounts;
    }

    public List<TrialBalanceRow> trialBalance(String tenantId, String fiscalYearId) {
        Map<String, BigDecimal[]> sums = new LinkedHashMap<>();
        for (JournalEntry entry : postedEntries(tenantId, fiscalYearId)) {
            for (JournalLine line : lines.findByEntryId(entry.getId())) {
                BigDecimal[] row = sums.computeIfAbsent(line.getAccountId(),
                        key -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                row[0] = row[0].add(line.getDebit());
                row[1] = row[1].add(line.getCredit());
            }
        }
        List<TrialBalanceRow> result = new ArrayList<>();
        for (Account account : accounts.list(tenantId, fiscalYearId)) {
            BigDecimal[] row = sums.get(account.getId());
            BigDecimal debit = row == null ? BigDecimal.ZERO : row[0];
            BigDecimal credit = row == null ? BigDecimal.ZERO : row[1];
            BigDecimal net = debit.subtract(credit);
            BigDecimal balanceDebit = account.getType().debitNormal()
                    ? net.max(BigDecimal.ZERO) : net.min(BigDecimal.ZERO).abs().negate();
            BigDecimal balanceCredit = account.getType().debitNormal()
                    ? net.min(BigDecimal.ZERO).abs() : net.negate();
            result.add(new TrialBalanceRow(account.getCode(), account.getName(), account.getType().name(),
                    debit, credit, balanceDebit.abs(), balanceCredit.abs()));
        }
        return result;
    }

    public List<LedgerRow> generalLedger(String tenantId, String fiscalYearId, String accountId) {
        Account account = accounts.byId(tenantId, accountId);
        BigDecimal running = BigDecimal.ZERO;
        List<LedgerRow> rows = new ArrayList<>();
        for (JournalEntry entry : postedEntries(tenantId, fiscalYearId)) {
            for (JournalLine line : lines.findByEntryId(entry.getId())) {
                if (!line.getAccountId().equals(accountId)) {
                    continue;
                }
                BigDecimal net = line.getDebit().subtract(line.getCredit());
                running = account.getType().debitNormal() ? running.add(net) : running.subtract(net);
                rows.add(new LedgerRow(entry.getNumber(), entry.getDate(), entry.getDescription(),
                        line.getDebit(), line.getCredit(), running));
            }
        }
        return rows;
    }

    public List<LedgerRow> subsidiaryLedger(String tenantId, String fiscalYearId, String accountId, String partyName) {
        Account account = accounts.byId(tenantId, accountId);
        List<LedgerRow> rows = new ArrayList<>();
        BigDecimal running = BigDecimal.ZERO;
        boolean debitNormal = account.getType().debitNormal();
        for (JournalEntry entry : postedEntries(tenantId, fiscalYearId)) {
            for (JournalLine line : lines.findByEntryId(entry.getId())) {
                if (!line.getAccountId().equals(accountId) || !partyName.equals(line.getPartyName())) {
                    continue;
                }
                BigDecimal net = line.getDebit().subtract(line.getCredit());
                running = debitNormal ? running.add(net) : running.subtract(net);
                rows.add(new LedgerRow(entry.getNumber(), entry.getDate(), entry.getDescription(),
                        line.getDebit(), line.getCredit(), running));
            }
        }
        return rows;
    }

    private List<JournalEntry> postedEntries(String tenantId, String fiscalYearId) {
        return entries.findByTenantIdAndFiscalYearIdOrderByDateAscNumberAsc(tenantId, fiscalYearId).stream()
                .filter(entry -> "POSTED".equals(entry.getStatus()))
                .toList();
    }

    public record TrialBalanceRow(String code, String name, String type, BigDecimal debit, BigDecimal credit,
                                  BigDecimal balanceDebit, BigDecimal balanceCredit) {
    }

    public record LedgerRow(Long entryNumber, java.time.LocalDate date, String description,
                            BigDecimal debit, BigDecimal credit, BigDecimal runningBalance) {
    }
}
