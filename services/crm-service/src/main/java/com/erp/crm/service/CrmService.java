// CrmService: contacts, lead qualification, opportunity pipeline and follow-ups.
package com.erp.crm.service;

import com.erp.crm.model.Contact;
import com.erp.crm.model.FollowUp;
import com.erp.crm.model.Lead;
import com.erp.crm.model.Opportunity;
import com.erp.crm.repository.ContactRepository;
import com.erp.crm.repository.FollowUpRepository;
import com.erp.crm.repository.LeadRepository;
import com.erp.crm.repository.OpportunityRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class CrmService {

    private static final Set<String> LEAD_STATUSES = Set.of("NEW", "CONTACTED", "QUALIFIED", "LOST");
    private static final Set<String> OPPORTUNITY_STAGES = Set.of("NEW", "PROPOSAL", "NEGOTIATION", "WON", "LOST");

    private final ContactRepository contacts;
    private final LeadRepository leads;
    private final OpportunityRepository opportunities;
    private final FollowUpRepository followUps;

    public CrmService(ContactRepository contacts, LeadRepository leads,
                      OpportunityRepository opportunities, FollowUpRepository followUps) {
        this.contacts = contacts;
        this.leads = leads;
        this.opportunities = opportunities;
        this.followUps = followUps;
    }

    public Contact createContact(String tenantId, String fullName, String company, String phone, String email) {
        return contacts.save(new Contact(tenantId, fullName, company, phone, email));
    }

    public Lead createLead(String tenantId, String name, String source, String phone) {
        return leads.save(new Lead(tenantId, name, source, phone));
    }

    public Lead setLeadStatus(String tenantId, String id, String status) {
        if (!LEAD_STATUSES.contains(status)) {
            throw new BadRequestException("unknown lead status " + status);
        }
        Lead lead = requireLead(tenantId, id);
        lead.setStatus(status);
        return leads.save(lead);
    }

    public Opportunity createOpportunity(String tenantId, String name, String leadId, BigDecimal amount) {
        return opportunities.save(new Opportunity(tenantId, name, leadId, amount));
    }

    public Opportunity setStage(String tenantId, String id, String stage) {
        if (!OPPORTUNITY_STAGES.contains(stage)) {
            throw new BadRequestException("unknown opportunity stage " + stage);
        }
        Opportunity opportunity = requireOpportunity(tenantId, id);
        opportunity.setStage(stage);
        return opportunities.save(opportunity);
    }

    public FollowUp scheduleFollowUp(String tenantId, String relatedType, String relatedId,
                                     String note, LocalDate dueDate) {
        if (!Set.of("CONTACT", "LEAD", "OPPORTUNITY").contains(relatedType)) {
            throw new BadRequestException("unknown related type " + relatedType);
        }
        return followUps.save(new FollowUp(tenantId, relatedType, relatedId, note, dueDate));
    }

    public FollowUp completeFollowUp(String tenantId, String id) {
        FollowUp followUp = followUps.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("follow-up not found"));
        followUp.markDone();
        return followUps.save(followUp);
    }

    public List<Contact> contacts(String tenantId) {
        return contacts.findByTenantId(tenantId);
    }

    public List<Lead> leads(String tenantId) {
        return leads.findByTenantId(tenantId);
    }

    public List<Opportunity> opportunities(String tenantId) {
        return opportunities.findByTenantId(tenantId);
    }

    public List<FollowUp> openFollowUps(String tenantId) {
        return followUps.findByTenantIdAndDoneFalse(tenantId);
    }

    private Lead requireLead(String tenantId, String id) {
        return leads.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("lead not found"));
    }

    private Opportunity requireOpportunity(String tenantId, String id) {
        return opportunities.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("opportunity not found"));
    }
}
