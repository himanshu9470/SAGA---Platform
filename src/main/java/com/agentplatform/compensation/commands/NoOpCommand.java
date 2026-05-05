package com.agentplatform.compensation.commands;

import com.agentplatform.compensation.CompensationCommand;

/**
 * Null-object compensation for steps that require no rollback
 * (e.g. read-only validation, sending notifications).
 */
public final class NoOpCommand implements CompensationCommand {

    public static final NoOpCommand INSTANCE = new NoOpCommand();

    private NoOpCommand() {}

    @Override
    public String getType() {
        return "NO_OP";
    }

    @Override
    public String getPayload() {
        return "{}";
    }

    @Override
    public void execute() {
        // Intentionally empty
    }
}
