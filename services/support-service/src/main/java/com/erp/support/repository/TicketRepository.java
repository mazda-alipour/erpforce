// TicketRepository: persistence for tickets.
package com.erp.support.repository;

import com.erp.support.model.Ticket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, String> {

    List<Ticket> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    List<Ticket> findByTenantIdAndUserIdOrderByCreatedAtDesc(String tenantId, String userId);

    Optional<Ticket> findByTenantIdAndId(String tenantId, String id);
}
