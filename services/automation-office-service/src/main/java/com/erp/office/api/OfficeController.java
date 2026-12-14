// OfficeController: REST surface for letters, referrals and workflows.
package com.erp.office.api;

import com.erp.office.model.Letter;
import com.erp.office.model.Referral;
import com.erp.office.model.WorkflowDefinition;
import com.erp.office.model.WorkflowInstance;
import com.erp.office.service.OfficeService;
import com.erp.shared.security.AuthContext;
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
@RequestMapping("/api/v1/office")
public class OfficeController {

    private final OfficeService office;

    public OfficeController(OfficeService office) {
        this.office = office;
    }

    public record LetterRequest(String title, String body, String direction, LocalDate date) {
    }

    public record ReferralRequest(String letterId, String fromUserId, String toUserId, String note) {
    }

    public record CompleteReferralRequest(String userId) {
    }

    public record WorkflowRequest(String name, List<String> steps) {
    }

    public record StartWorkflowRequest(String definitionId, String letterId) {
    }

    public record LetterView(String id, Long number, String title, String direction, String status) {
        static LetterView of(Letter letter) {
            return new LetterView(letter.getId(), letter.getNumber(), letter.getTitle(),
                    letter.getDirection(), letter.getStatus());
        }
    }

    public record ReferralView(String id, String letterId, String toUserId, String note, String status) {
        static ReferralView of(Referral referral) {
            return new ReferralView(referral.getId(), referral.getLetterId(), referral.getToUserId(),
                    referral.getNote(), referral.getStatus());
        }
    }

    public record WorkflowView(String id, String currentStep, String status) {
        static WorkflowView ofInstance(WorkflowInstance instance) {
            return new WorkflowView(instance.getId(), String.valueOf(instance.getCurrentStep()),
                    instance.getStatus());
        }

        static WorkflowView ofDefinition(WorkflowDefinition definition) {
            return new WorkflowView(definition.getId(), String.join(" > ", definition.getSteps()), "DEFINITION");
        }
    }

    @PostMapping("/letters")
    @ResponseStatus(HttpStatus.CREATED)
    public LetterView register(@RequestBody LetterRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LetterView.of(office.register(context.tenantId(), request.title(), request.body(),
                request.direction(), request.date()));
    }

    @PostMapping("/letters/{id}/send")
    public LetterView send(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LetterView.of(office.send(context.tenantId(), id));
    }

    @PostMapping("/letters/{id}/archive")
    public LetterView archive(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return LetterView.of(office.archive(context.tenantId(), id));
    }

    @PostMapping("/referrals")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferralView refer(@RequestBody ReferralRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ReferralView.of(office.refer(context.tenantId(), request.letterId(), request.fromUserId(),
                request.toUserId(), request.note()));
    }

    @PostMapping("/referrals/{id}/done")
    public ReferralView complete(@PathVariable String id, @RequestBody CompleteReferralRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return ReferralView.of(office.completeReferral(context.tenantId(), id, request.userId()));
    }

    @GetMapping("/inbox/{userId}")
    public List<ReferralView> inbox(@PathVariable String userId) {
        AuthContext context = AuthContext.current().orElseThrow();
        return office.inbox(context.tenantId(), userId).stream().map(ReferralView::of).toList();
    }

    @PostMapping("/workflows")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkflowView define(@RequestBody WorkflowRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return WorkflowView.ofDefinition(office.defineWorkflow(context.tenantId(), request.name(), request.steps()));
    }

    @PostMapping("/workflows/start")
    public WorkflowView start(@RequestBody StartWorkflowRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return WorkflowView.ofInstance(office.startWorkflow(context.tenantId(), request.definitionId(),
                request.letterId()));
    }

    @PostMapping("/workflows/{id}/advance")
    public WorkflowView advance(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return WorkflowView.ofInstance(office.advance(context.tenantId(), id));
    }

    @GetMapping("/letters")
    public List<LetterView> letters() {
        AuthContext context = AuthContext.current().orElseThrow();
        return office.letters(context.tenantId()).stream().map(LetterView::of).toList();
    }
}
