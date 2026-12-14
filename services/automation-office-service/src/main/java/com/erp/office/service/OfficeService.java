// OfficeService: letter registration, referrals and simple workflow execution.
package com.erp.office.service;

import com.erp.office.model.Letter;
import com.erp.office.model.Referral;
import com.erp.office.model.WorkflowDefinition;
import com.erp.office.model.WorkflowInstance;
import com.erp.office.repository.LetterRepository;
import com.erp.office.repository.ReferralRepository;
import com.erp.office.repository.WorkflowDefinitionRepository;
import com.erp.office.repository.WorkflowInstanceRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.NotFoundException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class OfficeService {

    private final LetterRepository letters;
    private final ReferralRepository referrals;
    private final WorkflowDefinitionRepository definitions;
    private final WorkflowInstanceRepository instances;

    public OfficeService(LetterRepository letters, ReferralRepository referrals,
                         WorkflowDefinitionRepository definitions, WorkflowInstanceRepository instances) {
        this.letters = letters;
        this.referrals = referrals;
        this.definitions = definitions;
        this.instances = instances;
    }

    public Letter register(String tenantId, String title, String body, String direction, LocalDate date) {
        if (!List.of("INCOMING", "OUTGOING", "INTERNAL").contains(direction)) {
            throw new BadRequestException("unknown letter direction " + direction);
        }
        Letter letter = new Letter(tenantId, title, body, direction, date);
        letter.setNumber(nextNumber(tenantId));
        return letters.save(letter);
    }

    public Letter send(String tenantId, String id) {
        Letter letter = requireLetter(tenantId, id);
        letter.send();
        return letters.save(letter);
    }

    public Letter archive(String tenantId, String id) {
        Letter letter = requireLetter(tenantId, id);
        letter.archive();
        return letters.save(letter);
    }

    public Referral refer(String tenantId, String letterId, String fromUserId, String toUserId, String note) {
        requireLetter(tenantId, letterId);
        return referrals.save(new Referral(tenantId, letterId, fromUserId, toUserId, note));
    }

    public Referral completeReferral(String tenantId, String id, String userId) {
        Referral referral = referrals.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("referral not found"));
        if (!referral.getToUserId().equals(userId)) {
            throw new BadRequestException("only the receiver can complete a referral");
        }
        referral.complete();
        return referrals.save(referral);
    }

    public List<Referral> inbox(String tenantId, String userId) {
        return referrals.findByTenantIdAndToUserIdAndStatus(tenantId, userId, "PENDING");
    }

    public WorkflowDefinition defineWorkflow(String tenantId, String name, List<String> steps) {
        if (steps == null || steps.size() < 2) {
            throw new BadRequestException("workflow needs at least two steps");
        }
        return definitions.save(new WorkflowDefinition(tenantId, name, steps));
    }

    public WorkflowInstance startWorkflow(String tenantId, String definitionId, String letterId) {
        WorkflowDefinition definition = definitions.findByTenantIdAndId(tenantId, definitionId)
                .orElseThrow(() -> new NotFoundException("workflow definition not found"));
        requireLetter(tenantId, letterId);
        return instances.save(new WorkflowInstance(tenantId, definition.getId(), letterId));
    }

    public WorkflowInstance advance(String tenantId, String instanceId) {
        WorkflowInstance instance = instances.findByTenantIdAndId(tenantId, instanceId)
                .orElseThrow(() -> new NotFoundException("workflow instance not found"));
        WorkflowDefinition definition = definitions.findByTenantIdAndId(tenantId, instance.getDefinitionId())
                .orElseThrow(() -> new NotFoundException("workflow definition not found"));
        if (!instance.advance(definition.getSteps().size())) {
            throw new BadRequestException("workflow already finished");
        }
        return instances.save(instance);
    }

    public List<Letter> letters(String tenantId) {
        return letters.findByTenantIdOrderByDateDesc(tenantId);
    }

    private Letter requireLetter(String tenantId, String id) {
        return letters.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("letter not found"));
    }

    private Long nextNumber(String tenantId) {
        return letters.findFirstByTenantIdOrderByNumberDesc(tenantId)
                .map(letter -> letter.getNumber() == null ? 1L : letter.getNumber() + 1)
                .orElse(1L);
    }
}
