// TicketMessageRepository: persistence for ticket messages.
package com.erp.support.repository;

import com.erp.support.model.TicketMessage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, String> {

    List<TicketMessage> findByTicketIdOrderByCreatedAtAsc(String ticketId);
}
