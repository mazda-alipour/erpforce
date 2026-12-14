// OfficeServiceTest: letter lifecycle, referrals and workflow progression.
package com.erp.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.office.model.Letter;
import com.erp.office.model.Referral;
import com.erp.office.model.WorkflowDefinition;
import com.erp.office.model.WorkflowInstance;
import com.erp.office.repository.LetterRepository;
import com.erp.office.repository.ReferralRepository;
import com.erp.office.repository.WorkflowDefinitionRepository;
import com.erp.office.repository.WorkflowInstanceRepository;
import com.erp.office.service.OfficeService;
import com.erp.shared.exception.BadRequestException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OfficeServiceTest {

    private OfficeService service;
    private Map<String, Letter> letterStore;
    private Map<String, Referral> referralStore;
    private Map<String, WorkflowDefinition> definitionStore;
    private Map<String, WorkflowInstance> instanceStore;

    @BeforeEach
    void setUp() {
        LetterRepository letters = org.mockito.Mockito.mock(LetterRepository.class);
        ReferralRepository referrals = org.mockito.Mockito.mock(ReferralRepository.class);
        WorkflowDefinitionRepository definitions = org.mockito.Mockito.mock(WorkflowDefinitionRepository.class);
        WorkflowInstanceRepository instances = org.mockito.Mockito.mock(WorkflowInstanceRepository.class);
        letterStore = new HashMap<>();
        referralStore = new HashMap<>();
        definitionStore = new HashMap<>();
        instanceStore = new HashMap<>();
        org.mockito.Mockito.when(letters.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Letter letter = inv.getArgument(0);
            letterStore.put(letter.getId(), letter);
            return letter;
        });
        org.mockito.Mockito.when(letters.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(letterStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(letters.findFirstByTenantIdOrderByNumberDesc(org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> letterStore.values().stream()
                        .filter(letter -> letter.getNumber() != null)
                        .max(java.util.Comparator.comparing(Letter::getNumber)));
        org.mockito.Mockito.when(referrals.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Referral referral = inv.getArgument(0);
            referralStore.put(referral.getId(), referral);
            return referral;
        });
        org.mockito.Mockito.when(referrals.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(referralStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(referrals.findByTenantIdAndToUserIdAndStatus(
                        org.mockito.Mockito.eq("tenant-1"), org.mockito.Mockito.anyString(),
                        org.mockito.Mockito.eq("PENDING")))
                .thenAnswer(inv -> referralStore.values().stream()
                        .filter(referral -> referral.getToUserId().equals(inv.getArgument(1))
                                && "PENDING".equals(referral.getStatus())).toList());
        org.mockito.Mockito.when(definitions.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            WorkflowDefinition definition = inv.getArgument(0);
            definitionStore.put(definition.getId(), definition);
            return definition;
        });
        org.mockito.Mockito.when(definitions.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(definitionStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(instances.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            WorkflowInstance instance = inv.getArgument(0);
            instanceStore.put(instance.getId(), instance);
            return instance;
        });
        org.mockito.Mockito.when(instances.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(instanceStore.get(inv.getArgument(1))));
        service = new OfficeService(letters, referrals, definitions, instances);
    }

    @Test
    void lettersGetSequentialNumbers() {
        Letter first = service.register("tenant-1", "نامه اول", "متن", "OUTGOING", LocalDate.now());
        Letter second = service.register("tenant-1", "نامه دوم", "متن", "INCOMING", LocalDate.now());
        assertThat(first.getNumber()).isEqualTo(1);
        assertThat(second.getNumber()).isEqualTo(2);
    }

    @Test
    void unknownDirectionIsRejected() {
        assertThatThrownBy(() -> service.register("tenant-1", "t", "b", "SIDEWAYS", LocalDate.now()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void referralOnlyReceiverCompletes() {
        Letter letter = service.register("tenant-1", "t", "b", "INTERNAL", LocalDate.now());
        Referral referral = service.refer("tenant-1", letter.getId(), "user-a", "user-b", "لطفا بررسی");
        assertThatThrownBy(() -> service.completeReferral("tenant-1", referral.getId(), "user-c"))
                .isInstanceOf(BadRequestException.class);
        assertThat(service.completeReferral("tenant-1", referral.getId(), "user-b").getStatus())
                .isEqualTo("DONE");
    }

    @Test
    void workflowRunsToCompletion() {
        Letter letter = service.register("tenant-1", "t", "b", "INTERNAL", LocalDate.now());
        WorkflowDefinition definition = service.defineWorkflow("tenant-1", "بررسی مدیریت",
                List.of("مدیر واحد", "مدیرعامل", "امدارها"));
        WorkflowInstance instance = service.startWorkflow("tenant-1", definition.getId(), letter.getId());
        assertThat(service.advance("tenant-1", instance.getId()).getStatus()).isEqualTo("RUNNING");
        assertThat(service.advance("tenant-1", instance.getId()).getStatus()).isEqualTo("RUNNING");
        assertThat(service.advance("tenant-1", instance.getId()).getStatus()).isEqualTo("DONE");
        assertThatThrownBy(() -> service.advance("tenant-1", instance.getId()))
                .isInstanceOf(BadRequestException.class);
    }
}
