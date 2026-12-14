// CommitOutcome: result of committing one staged row.
package com.erp.integration.pipeline;

public record CommitOutcome(boolean success, String referenceId, String error) {
    public static CommitOutcome ok(String referenceId) {
        return new CommitOutcome(true, referenceId, null);
    }

    public static CommitOutcome failed(String error) {
        return new CommitOutcome(false, null, error);
    }
}
