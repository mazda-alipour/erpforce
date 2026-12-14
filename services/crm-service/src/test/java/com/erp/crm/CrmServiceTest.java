// CrmServiceTest: lead/opportunity pipelines and follow-up completion.
package com.erp.crm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.crm.model.FollowUp;
import com.erp.crm.model.Lead;
import com.erp.crm.model.Opportunity;
import com.erp.crm.repository.ContactRepository;
import com.erp.crm.repository.FollowUpRepository;
import com.erp.crm.repository.LeadRepository;
import com.erp.crm.repository.OpportunityRepository;
import com.erp.crm.service.CrmService;
import com.erp.shared.exception.BadRequestException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CrmServiceTest {

    private CrmService service;
    private Map<String, Lead> leadStore;
    private Map<String, Opportunity> opportunityStore;
    private Map<String, FollowUp> followUpStore;

    @BeforeEach
    void setUp() {
        LeadRepository leads = org.mockito.Mockito.mock(LeadRepository.class);
        OpportunityRepository opportunities = org.mockito.Mockito.mock(OpportunityRepository.class);
        FollowUpRepository followUps = org.mockito.Mockito.mock(FollowUpRepository.class);
        leadStore = new HashMap<>();
        opportunityStore = new HashMap<>();
        followUpStore = new HashMap<>();
        org.mockito.Mockito.when(leads.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Lead lead = inv.getArgument(0);
            leadStore.put(lead.getId(), lead);
            return lead;
        });
        org.mockito.Mockito.when(leads.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(leadStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(leads.findByTenantId(org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> leadStore.values().stream()
                        .filter(lead -> lead.getTenantId().equals(inv.getArgument(0))).toList());
        org.mockito.Mockito.when(opportunities.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Opportunity opportunity = inv.getArgument(0);
            opportunityStore.put(opportunity.getId(), opportunity);
            return opportunity;
        });
        org.mockito.Mockito.when(opportunities.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(opportunityStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(followUps.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            FollowUp followUp = inv.getArgument(0);
            followUpStore.put(followUp.getId(), followUp);
            return followUp;
        });
        org.mockito.Mockito.when(followUps.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(followUpStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(followUps.findByTenantIdAndDoneFalse(org.mockito.Mockito.eq("tenant-1")))
                .thenAnswer(inv -> followUpStore.values().stream()
                        .filter(followUp -> !followUp.isDone()).toList());
        service = new CrmService(org.mockito.Mockito.mock(ContactRepository.class), leads,
                opportunities, followUps);
    }

    @Test
    void leadLifecycleTransitions() {
        Lead lead = service.createLead("tenant-1", "سرمایه‌گذار", "campaign", "0912");
        assertThat(lead.getStatus()).isEqualTo("NEW");
        assertThat(service.setLeadStatus("tenant-1", lead.getId(), "QUALIFIED").getStatus())
                .isEqualTo("QUALIFIED");
        assertThatThrownBy(() -> service.setLeadStatus("tenant-1", lead.getId(), "UNKNOWN"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void opportunityStagesAreGuarded() {
        Opportunity opportunity = service.createOpportunity("tenant-1", "فروش عمده", null,
                new BigDecimal("50000000"));
        assertThat(service.setStage("tenant-1", opportunity.getId(), "NEGOTIATION").getStage())
                .isEqualTo("NEGOTIATION");
        assertThatThrownBy(() -> service.setStage("tenant-1", opportunity.getId(), "BAD"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void followUpsOpenListExcludesCompleted() {
        FollowUp followUp = service.scheduleFollowUp("tenant-1", "LEAD", "lead-1",
                "تماس پیگیری", LocalDate.of(2025, 4, 10));
        assertThat(service.openFollowUps("tenant-1")).hasSize(1);
        service.completeFollowUp("tenant-1", followUp.getId());
        assertThat(service.openFollowUps("tenant-1")).isEmpty();
    }

    @Test
    void followUpRelatedTypeGuarded() {
        assertThatThrownBy(() -> service.scheduleFollowUp("tenant-1", "BAD", "x", "note", LocalDate.now()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void listsAreTenantScoped() {
        service.createLead("tenant-1", "a", "s", null);
        service.createLead("tenant-9", "b", "s", null);
        List<Lead> tenantLeads = service.leads("tenant-1");
        assertThat(tenantLeads).extracting(Lead::getName).containsExactly("a");
    }
}
