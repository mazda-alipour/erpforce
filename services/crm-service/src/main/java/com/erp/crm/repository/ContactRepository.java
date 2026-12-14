// ContactRepository: persistence for contacts.
package com.erp.crm.repository;

import com.erp.crm.model.Contact;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, String> {

    List<Contact> findByTenantId(String tenantId);

    Optional<Contact> findByTenantIdAndId(String tenantId, String id);
}
