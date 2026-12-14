// CommitSink: target-side plugin that persists one canonical row into an owning service.
package com.erp.integration.pipeline;

import com.erp.integration.canonical.EntityType;
import java.util.Map;

public interface CommitSink {

    EntityType entityType();

    CommitOutcome commitRow(String tenantId, Map<String, Object> canonical, String bearerToken);
}
