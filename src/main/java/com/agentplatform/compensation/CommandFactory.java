package com.agentplatform.compensation;

import com.agentplatform.compensation.commands.NoOpCommand;
import com.agentplatform.compensation.commands.RefundPaymentCommand;
import com.agentplatform.compensation.commands.RestoreInventoryCommand;

/**
 * Reconstructs a {@link CompensationCommand} from a persisted
 * {@link CompensationEntry} using the stored type discriminator and JSON payload.
 *
 * <p>Register new command types here when you add them.
 */
public final class CommandFactory {

    private CommandFactory() {} // utility class

    public static CompensationCommand from(CompensationEntry entry) {
        return switch (entry.getCommandType()) {
            case "REFUND_PAYMENT"     -> RefundPaymentCommand.fromPayload(entry.getCommandPayload());
            case "RESTORE_INVENTORY"  -> RestoreInventoryCommand.fromPayload(entry.getCommandPayload());
            case "NO_OP"              -> NoOpCommand.INSTANCE;
            default -> throw new IllegalArgumentException(
                    "Unknown compensation command type: " + entry.getCommandType());
        };
    }
}
