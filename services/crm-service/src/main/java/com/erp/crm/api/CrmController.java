// CrmController: REST surface for the CRM module.
package com.erp.crm.api;

import com.erp.crm.model.Contact;
import com.erp.crm.model.FollowUp;
import com.erp.crm.model.Lead;
import com.erp.crm.model.Opportunity;
import com.erp.crm.service.CrmService;
import com.erp.shared.security.AuthContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/crm")
public class CrmController {

    private final CrmService crm;

    public CrmController(CrmService crm) {
        this.crm = crm;
    }

    public record ContactRequest(String fullName, String company, String phone, String email) {
    }

    public record LeadRequest(String name, String source, String phone) {
    }

    public record StatusRequest(String status) {
    }

    public record OpportunityRequest(String name, String leadId, BigDecimal amount) {
    }

    public record StageRequest(String stage) {
    }

    public record FollowUpRequest(String relatedType, String relatedId, String note, LocalDate dueDate) {
    }

    public record LeadView(String id, String name, String source, String phone, String status) {
        static LeadView of(Lead lead) {
            return new LeadView(lead.getId(), lead.getName(), lead.getSource(), lead.getPhone(), lead.getStatus());
        }
    }

    public record OpportunityView(String id, String name, BigDecimal amount, String stage) {
        static OpportunityView of(Opportunity opportunity) {
            return new OpportunityView(opportunity.getId(), opportunity.getName(),
                    opportunity.getAmount(), opportunity.getStage());
        }
    }

    public record FollowUpView(String id, String relatedType, String relatedId, String note,
                               LocalDate dueDate, boolean done) {
        static FollowUpView of(FollowUp followUp) {
            return new FollowUpView(followUp.getId(), followUp.getRelatedType(), followUp.getRelatedId(),
                    followUp.getNote(), followUp.getDueDate(), followUp.isDone());
        }
    }

    @PostMapping("/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    public Contact createContact(@RequestBody ContactRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return crm.createContact(context.tenantId(), request.fullName(), request.company(),
                request.phone(), request.email());
    }

    @GetMapping("/contacts")
    public List<Contact> contacts() {
        AuthContext context = AuthContext.current().orElseThrow();
        return crm.contacts(context.tenantId());
    }

    @PostMapping("/leads")
    @ResponseStatus(HttpStatus.CREATED)
    public LeadView createLead(@RequestBody LeadRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LeadView.of(crm.createLead(context.tenantId(), request.name(), request.source(), request.phone()));
    }

    @PostMapping("/leads/{id}/status")
    public LeadView setStatus(@PathVariable String id, @RequestBody StatusRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LeadView.of(crm.setLeadStatus(context.tenantId(), id, request.status()));
    }

    @PostMapping("/opportunities")
    @ResponseStatus(HttpStatus.CREATED)
    public OpportunityView createOpportunity(@RequestBody OpportunityRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return OpportunityView.of(crm.createOpportunity(context.tenantId(), request.name(),
                request.leadId(), request.amount()));
    }

    @PostMapping("/opportunities/{id}/stage")
    public OpportunityView setStage(@PathVariable String id, @RequestBody StageRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return OpportunityView.of(crm.setStage(context.tenantId(), id, request.stage()));
    }

    @PostMapping("/follow-ups")
    @ResponseStatus(HttpStatus.CREATED)
    public FollowUpView schedule(@RequestBody FollowUpRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return FollowUpView.of(crm.scheduleFollowUp(context.tenantId(), request.relatedType(),
                request.relatedId(), request.note(), request.dueDate()));
    }

    @PostMapping("/follow-ups/{id}/done")
    public FollowUpView complete(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return FollowUpView.of(crm.completeFollowUp(context.tenantId(), id));
    }

    @GetMapping("/follow-ups")
    public List<FollowUpView> open() {
        AuthContext context = AuthContext.current().orElseThrow();
        return crm.openFollowUps(context.tenantId()).stream().map(FollowUpView::of).toList();
    }

    @GetMapping("/opportunities")
    public List<OpportunityView> opportunities() {
        AuthContext context = AuthContext.current().orElseThrow();
        return crm.opportunities(context.tenantId()).stream().map(OpportunityView::of).toList();
    }

    @GetMapping("/leads")
    public List<LeadView> leads() {
        AuthContext context = AuthContext.current().orElseThrow();
        return crm.leads(context.tenantId()).stream().map(LeadView::of).toList();
    }
}
