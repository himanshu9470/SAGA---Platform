package com.agentplatform.compensation;

/**
 * A serializable, idempotent compensation action.
 *
 * <p>Implementations MUST be rebuildable from {@link #getType()} and
 * {@link #getPayload()} alone — no captured lambdas, no transient references.
 * This is the contract that makes compensations safe to persist in PostgreSQL
 * and replay after a process restart.
 */
public interface CompensationCommand {

    /** Discriminator used by {@link CommandFactory} to reconstruct the command. */
    String getType();

    /** JSON-serialized payload containing all data needed for execution. */
    String getPayload();

    /** Execute the compensation (must be idempotent). */
    void execute();
}
