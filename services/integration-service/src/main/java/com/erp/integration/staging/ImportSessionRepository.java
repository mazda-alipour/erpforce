// ImportSessionRepository: MongoDB access for import sessions.
package com.erp.integration.staging;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ImportSessionRepository extends MongoRepository<ImportSessionDocument, String> {

    List<ImportSessionDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<ImportSessionDocument> findByIdAndTenantId(String id, String tenantId);
}
