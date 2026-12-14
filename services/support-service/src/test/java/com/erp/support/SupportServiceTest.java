// SupportServiceTest: ownership guards, message history and status transitions.
package com.erp.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.support.model.Ticket;
import com.erp.support.model.TicketMessage;
import com.erp.support.repository.TicketMessageRepository;
import com.erp.support.repository.TicketRepository;
import com.erp.support.service.SupportService;
import com.erp.shared.exception.ForbiddenException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SupportServiceTest {

    private SupportService service;
    private Map<String, Ticket> ticketStore;
    private Map<String, TicketMessage> messageStore;

    @BeforeEach
    void setUp() {
        TicketRepository tickets = org.mockito.Mockito.mock(TicketRepository.class);
        TicketMessageRepository messages = org.mockito.Mockito.mock(TicketMessageRepository.class);
        ticketStore = new HashMap<>();
        messageStore = new HashMap<>();
        org.mockito.Mockito.when(tickets.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            Ticket ticket = inv.getArgument(0);
            ticketStore.put(ticket.getId(), ticket);
            return ticket;
        });
        org.mockito.Mockito.when(tickets.findByTenantIdAndId(org.mockito.Mockito.eq("tenant-1"),
                        org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> Optional.ofNullable(ticketStore.get(inv.getArgument(1))));
        org.mockito.Mockito.when(tickets.findByTenantIdAndUserIdOrderByCreatedAtDesc(
                        org.mockito.Mockito.eq("tenant-1"), org.mockito.Mockito.eq("user-1")))
                .thenAnswer(inv -> ticketStore.values().stream()
                        .filter(t -> t.getUserId().equals("user-1")).toList());
        org.mockito.Mockito.when(messages.save(org.mockito.Mockito.any())).thenAnswer(inv -> {
            TicketMessage message = inv.getArgument(0);
            messageStore.put(message.getId(), message);
            return message;
        });
        org.mockito.Mockito.when(messages.findByTicketIdOrderByCreatedAtAsc(org.mockito.Mockito.anyString()))
                .thenAnswer(inv -> messageStore.values().stream()
                        .filter(m -> m.getTicketId().equals(inv.getArgument(0))
                                && ticketStore.containsKey(inv.getArgument(0)))
                        .sorted(java.util.Comparator.comparing(TicketMessage::getCreatedAt)).toList());
        service = new SupportService(tickets, messages);
    }

    @Test
    void createAndOwnershipGuard() {
        Ticket mine = service.create("tenant-1", "user-1", "مشکل ورود", "HIGH");
        Ticket other = service.create("tenant-1", "user-9", "دیگر", null);
        assertThat(service.get("tenant-1", "user-1", mine.getId()).getSubject()).isEqualTo("مشکل ورود");
        assertThatThrownBy(() -> service.get("tenant-1", "user-1", other.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void userMessageMarksTicketAnsweredAndHistoryOrders() {
        Ticket ticket = service.create("tenant-1", "user-1", "s", null);
        service.appendMessage("tenant-1", "user-1", ticket.getId(), "AGENT", "سلام");
        service.appendMessage("tenant-1", "user-1", ticket.getId(), "USER", "مشکل دارم");
        assertThat(ticketStore.get(ticket.getId()).getStatus()).isEqualTo("ANSWERED");
        assertThat(service.history("tenant-1", "user-1", ticket.getId())).hasSize(2);
    }

    @Test
    void closeTicket() {
        Ticket ticket = service.create("tenant-1", "user-1", "s", null);
        assertThat(service.close("tenant-1", "user-1", ticket.getId()).getStatus()).isEqualTo("CLOSED");
    }

    @Test
    void myTicketsAreFilteredByUser() {
        service.create("tenant-1", "user-1", "mine", null);
        service.create("tenant-1", "user-9", "theirs", null);
        assertThat(service.myTickets("tenant-1", "user-1")).hasSize(1);
    }
}
