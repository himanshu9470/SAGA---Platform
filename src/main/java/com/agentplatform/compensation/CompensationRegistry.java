package com.agentplatform.compensation;

import java.util.List;

/**
 * Persistence layer for compensation commands. All registered compensations
 * are stored durably so they survive process crashes and can be retried.
 */
public interface CompensationRegistry {

    /** Persist a compensation command for a saga step. */
    void register(String agentId, String stepId, String stepName,
                  CompensationCommand command);

    /** Retrieve all un-executed compensations for an agent (newest first). */
    List<CompensationEntry> getPendingCompensations(String agentId);

    /** Mark a single compensation entry as executed. */
    void markExecuted(String entryId);

    /**
     * Execute all pending compensations for the given agent in LIFO order
     * (most recently registered first), marking each as executed on success.
     */
    void compensateAll(String agentId);

    /**
     * Remove all compensation entries for a successful saga — they were
     * registered speculatively and are no longer needed.
     */
    void clearForAgent(String agentId);

    /**
     * Mark all entries for a successful saga as "completed" — the saga
     * succeeded so no compensation is needed, but entries are kept for audit.
     */
    void markAllCompleted(String agentId);
}
