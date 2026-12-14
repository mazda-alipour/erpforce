// SupportController: ticket endpoints used by the frontend and the core chat agent.
package com.erp.support.api;

import com.erp.support.model.Ticket;
import com.erp.support.model.TicketMessage;
import com.erp.support.service.SupportService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/support")
public class SupportController {

    private final SupportService support;

    public SupportController(SupportService support) {
        this.support = support;
    }

    public record CreateRequest(String subject, String priority) {
    }

    public record MessageRequest(String body, String authorType) {
    }

    public record TicketView(String id, String subject, String status, String priority, String createdAt) {
        static TicketView of(Ticket ticket) {
            return new TicketView(ticket.getId(), ticket.getSubject(), ticket.getStatus(),
                    ticket.getPriority(), ticket.getCreatedAt().toString());
        }
    }

    public record MessageView(String id, String authorType, String body, String createdAt) {
        static MessageView of(TicketMessage message) {
            return new MessageView(message.getId(), message.getAuthorType(), message.getBody(),
                    message.getCreatedAt().toString());
        }
    }

    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketView create(@RequestBody CreateRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return TicketView.of(support.create(context.tenantId(), context.userId(), request.subject(),
                request.priority()));
    }

    @GetMapping("/tickets")
    public List<TicketView> myTickets() {
        AuthContext context = AuthContext.current().orElseThrow();
        return support.myTickets(context.tenantId(), context.userId())
                .stream().map(TicketView::of).toList();
    }

    @GetMapping("/tickets/{id}")
    public Map<String, Object> detail(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        Ticket ticket = support.get(context.tenantId(), context.userId(), id);
        List<MessageView> messages = support.history(context.tenantId(), context.userId(), id)
                .stream().map(MessageView::of).toList();
        return Map.of("ticket", TicketView.of(ticket), "messages", messages);
    }

    @PostMapping("/tickets/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageView append(@PathVariable String id, @RequestBody MessageRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return MessageView.of(support.appendMessage(context.tenantId(), context.userId(), id,
                request.authorType(), request.body()));
    }

    @PostMapping("/tickets/{id}/close")
    public TicketView close(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return TicketView.of(support.close(context.tenantId(), context.userId(), id));
    }
}
