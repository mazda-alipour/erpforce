// JournalEntriesController: manual journal entries, posting and listing.
package com.erp.accounting.api;

import com.erp.accounting.model.JournalEntry;
import com.erp.accounting.service.JournalService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounting/journal-entries")
public class JournalEntriesController {

    private final JournalService journals;

    public JournalEntriesController(JournalService journals) {
        this.journals = journals;
    }

    public record LineDto(String accountId, BigDecimal debit, BigDecimal credit, String description, String partyName) {
    }

    public record EntryView(String id, Long number, LocalDate date, String description,
                            String status, String source, List<LineDto> lines) {
        static EntryView of(JournalEntry entry) {
            List<LineDto> lines = entry.getLines().stream()
                    .map(line -> new LineDto(line.getAccountId(), line.getDebit(), line.getCredit(),
                            line.getDescription(), line.getPartyName()))
                    .toList();
            return new EntryView(entry.getId(), entry.getNumber(), entry.getDate(), entry.getDescription(),
                    entry.getStatus(), entry.getSource(), lines);
        }
    }

    public record CreateRequest(String fiscalYearId, LocalDate date, String description, List<LineDto> lines) {
        JournalService.CreateEntryInput toInput(String tenantId) {
            List<JournalService.LineInput> inputs = lines.stream()
                    .map(line -> new JournalService.LineInput(line.accountId(), line.debit(), line.credit(),
                            line.description(), line.partyName()))
                    .toList();
            return new JournalService.CreateEntryInput(tenantId, fiscalYearId, date, description, inputs);
        }
    }

    @PostMapping
    public EntryView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return EntryView.of(journals.createDraft(request.toInput(context.tenantId())));
    }

    @PostMapping("/{id}/post")
    public EntryView post(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return EntryView.of(journals.post(context.tenantId(), id));
    }

    @GetMapping
    public List<EntryView> list(@RequestParam String fiscalYearId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return journals.list(context.tenantId(), fiscalYearId).stream().map(EntryView::of).toList();
    }

    @GetMapping("/{id}")
    public EntryView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return EntryView.of(journals.get(context.tenantId(), id));
    }
}
