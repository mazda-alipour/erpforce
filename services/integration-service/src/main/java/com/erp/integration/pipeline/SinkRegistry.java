// SinkRegistry: resolves the CommitSink plugin registered for an entity type.
package com.erp.integration.pipeline;

import com.erp.integration.canonical.EntityType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SinkRegistry {

    private final Map<EntityType, CommitSink> sinks = new EnumMap<>(EntityType.class);

    public SinkRegistry(List<CommitSink> registered) {
        for (CommitSink sink : registered) {
            sinks.put(sink.entityType(), sink);
        }
    }

    public Optional<CommitSink> forType(EntityType entityType) {
        return Optional.ofNullable(sinks.get(entityType));
    }
}
