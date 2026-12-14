// StagedRowRepository: MongoDB access for staged rows of a session.
package com.erp.integration.staging;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface StagedRowRepository extends MongoRepository<StagedRowDocument, String> {

    List<StagedRowDocument> findBySessionIdOrderByRowIndex(String sessionId);

    void deleteBySessionId(String sessionId);
}
