// SupportService: ticket lifecycle and chat history.
package com.erp.support.service;

import com.erp.support.model.Ticket;
import com.erp.support.model.TicketMessage;
import com.erp.support.repository.TicketMessageRepository;
import com.erp.support.repository.TicketRepository;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SupportService {

    private final TicketRepository tickets;
    private final TicketMessageRepository messages;

    public SupportService(TicketRepository tickets, TicketMessageRepository messages) {
        this.tickets = tickets;
        this.messages = messages;
    }

    public Ticket create(String tenantId, String userId, String subject, String priority) {
        return tickets.save(new Ticket(tenantId, userId, subject, priority));
    }

    public Ticket get(String tenantId, String userId, String id) {
        Ticket ticket = tickets.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new NotFoundException("ticket not found"));
        if (!ticket.getUserId().equals(userId)) {
            throw new ForbiddenException("ticket belongs to another user");
        }
        return ticket;
    }

    public List<Ticket> myTickets(String tenantId, String userId) {
        return tickets.findByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId);
    }

    public TicketMessage appendMessage(String tenantId, String userId, String ticketId,
                                       String authorType, String body) {
        get(tenantId, userId, ticketId);
        TicketMessage message = messages.save(new TicketMessage(ticketId, userId, authorType, body));
        if ("USER".equals(authorType)) {
            Ticket ticket = tickets.findByTenantIdAndId(tenantId, ticketId).orElseThrow();
            ticket.answer();
            tickets.save(ticket);
        }
        return message;
    }

    public List<TicketMessage> history(String tenantId, String userId, String ticketId) {
        get(tenantId, userId, ticketId);
        return messages.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public Ticket close(String tenantId, String userId, String id) {
        Ticket ticket = get(tenantId, userId, id);
        ticket.close();
        return tickets.save(ticket);
    }
}
