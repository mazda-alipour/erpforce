// ChequeService: cheque lifecycle with journal postings on clearance.
package com.erp.accounting.service;

import com.erp.accounting.model.BankAccount;
import com.erp.accounting.model.Cheque;
import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.model.JournalLine;
import com.erp.accounting.repository.BankAccountRepository;
import com.erp.accounting.repository.ChequeRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ChequeService {

    private final ChequeRepository cheques;
    private final BankAccountRepository banks;
    private final JournalService journals;
    private final AccountService accounts;

    public ChequeService(ChequeRepository cheques, BankAccountRepository banks,
                         JournalService journals, AccountService accounts) {
        this.cheques = cheques;
        this.banks = banks;
        this.journals = journals;
        this.accounts = accounts;
    }

    public Cheque create(String tenantId, String fiscalYearId, String direction, String chequeNumber,
                         String bankName, LocalDate dueDate, BigDecimal amount, String partyName) {
        return cheques.save(new Cheque(tenantId, fiscalYearId, direction, chequeNumber, bankName,
                dueDate, amount, partyName));
    }

    public Cheque deposit(String tenantId, String id, String bankAccountId) {
        Cheque cheque = require(tenantId, id);
        if (!cheque.received()) {
            throw new BadRequestException("issued cheques are not deposited");
        }
        if (!"IN_HAND".equals(cheque.getStatus())) {
            throw new BadRequestException("cheque is not in hand");
        }
        banks.findByTenantIdAndId(tenantId, bankAccountId)
                .orElseThrow(() -> new NotFoundException("bank account not found"));
        cheque.deposit(bankAccountId);
        return cheques.save(cheque);
    }

    public Cheque clear(String tenantId, String fiscalYearId, String id, LocalDate clearedOn) {
        Cheque cheque = require(tenantId, id);
        if ("CLEARED".equals(cheque.getStatus()) || "BOUNCED".equals(cheque.getStatus())) {
            throw new BadRequestException("cheque already settled");
        }
        if (cheque.received()) {
            String bankAccountId = cheque.getBankAccountId();
            if (bankAccountId == null) {
                throw new BadRequestException("cheque must be deposited before clearing");
            }
            BankAccount bank = banks.findByTenantIdAndId(tenantId, bankAccountId)
                    .orElseThrow(() -> new NotFoundException("bank account not found"));
            String chequeAccount = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.CHEQUES_RECEIVABLE).getId();
            JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, clearedOn,
                    "cheque cleared " + cheque.getChequeNumber(), "AUTO");
            entry.addLine(new JournalLine(null, bank.getGlAccountId(), cheque.getAmount(), null, null, null));
            entry.addLine(new JournalLine(null, chequeAccount, null, cheque.getAmount(), cheque.getPartyName(), cheque.getPartyName()));
            JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
            cheque.linkJournal(posted.getId());
        } else {
            String bankAccountId = cheque.getBankAccountId();
            if (bankAccountId == null) {
                throw new BadRequestException("issued cheque needs a bank account before clearing");
            }
            BankAccount bank = banks.findByTenantIdAndId(tenantId, bankAccountId)
                    .orElseThrow(() -> new NotFoundException("bank account not found"));
            String chequeAccount = accounts.byCode(tenantId, fiscalYearId, StandardAccounts.CHEQUES_PAYABLE).getId();
            JournalEntry entry = new JournalEntry(tenantId, fiscalYearId, clearedOn,
                    "issued cheque cleared " + cheque.getChequeNumber(), "AUTO");
            entry.addLine(new JournalLine(null, chequeAccount, cheque.getAmount(), null, cheque.getPartyName(), cheque.getPartyName()));
            entry.addLine(new JournalLine(null, bank.getGlAccountId(), null, cheque.getAmount(), null, null));
            JournalEntry posted = journals.post(tenantId, journals.saveAuto(toInput(entry)));
            cheque.linkJournal(posted.getId());
        }
        cheque.setStatus("CLEARED");
        return cheques.save(cheque);
    }

    public Cheque bounce(String tenantId, String id) {
        Cheque cheque = require(tenantId, id);
        if ("CLEARED".equals(cheque.getStatus()) || "BOUNCED".equals(cheque.getStatus())) {
            throw new BadRequestException("cheque already settled");
        }
        cheque.setStatus("BOUNCED");
        return cheques.save(cheque);
    }

    public java.util.List<Cheque> list(String tenantId, String status) {
        return status == null ? cheques.findAll().stream()
                .filter(cheque -> cheque.getTenantId().equals(tenantId)).toList()
                : cheques.findByTenantIdAndStatus(tenantId, status);
    }

    private Cheque require(String tenantId, String id) {
        return cheques.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("cheque not found"));
    }

    private JournalService.CreateEntryInput toInput(JournalEntry entry) {
        List<JournalService.LineInput> lines = entry.getLines().stream()
                .map(line -> new JournalService.LineInput(line.getAccountId(), line.getDebit(), line.getCredit(),
                        line.getDescription(), line.getPartyName()))
                .toList();
        return new JournalService.CreateEntryInput(entry.getTenantId(), entry.getFiscalYearId(),
                entry.getDate(), entry.getDescription(), lines);
    }
}
