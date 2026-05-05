package com.agentplatform.compensation;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity representing a persisted compensation command.
 * Stored in the {@code compensation_entries} table managed by Flyway.
 */
@Entity
@Table(name = "compensation_entries")
public class CompensationEntry {

    @Id
    private String id;

    @Column(name = "agent_id", nullable = false)
    private String agentId;

    @Column(name = "step_id", nullable = false)
    private String stepId;

    @Column(name = "step_name", nullable = false)
    private String stepName;

    @Column(name = "command_type", nullable = false, length = 100)
    private String commandType;

    @Column(name = "command_payload", columnDefinition = "TEXT", nullable = false)
    private String commandPayload;

    @Column(nullable = false)
    private boolean executed;

    @Column(name = "executed_at")
    private LocalDateTime executedAt;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // ── JPA no-arg constructor ──
    protected CompensationEntry() {}

    public CompensationEntry(String agentId, String stepId, String stepName,
                             CompensationCommand command) {
        this.id = UUID.randomUUID().toString();
        this.agentId = agentId;
        this.stepId = stepId;
        this.stepName = stepName;
        this.commandType = command.getType();
        this.commandPayload = command.getPayload();
        this.executed = false;
        this.retryCount = 0;
        this.createdAt = LocalDateTime.now();
    }

    // ── Getters ──

    public String getId() { return id; }
    public String getAgentId() { return agentId; }
    public String getStepId() { return stepId; }
    public String getStepName() { return stepName; }
    public String getCommandType() { return commandType; }
    public String getCommandPayload() { return commandPayload; }
    public boolean isExecuted() { return executed; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public int getRetryCount() { return retryCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    // ── Mutators (compensation lifecycle) ──

    public void markExecuted() {
        this.executed = true;
        this.executedAt = LocalDateTime.now();
    }

    public void incrementRetryCount() {
        this.retryCount++;
    }
}
