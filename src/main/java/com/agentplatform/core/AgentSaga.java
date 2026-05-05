package com.agentplatform.core;

import com.agentplatform.compensation.CompensationCommand;
import com.agentplatform.compensation.CompensationRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Orchestrates a linear sequence of saga steps with automatic compensation
 * on failure. Steps execute in order; if any step throws, all previously
 * completed steps are compensated in LIFO order.
 *
 * <p>Compensation commands are <b>command objects</b> (not serialized lambdas),
 * persisted to PostgreSQL so they survive process restarts.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * AgentSaga.create(registry)
 *     .step("validate",
 *           ctx -> validate(ctx.getData()),
 *           ctx -> NoOpCommand.INSTANCE)
 *     .step("charge",
 *           ctx -> charge(ctx.getData()),
 *           ctx -> new RefundPaymentCommand(ctx.getData().getPaymentId()))
 *     .execute(orderData);
 * }</pre>
 *
 * @param <T> the type of the saga data payload
 */
public class AgentSaga<T> {

    private final String agentId;
    private final List<SagaStep<T>> steps = new ArrayList<>();
    private final CompensationRegistry compensationRegistry;

    private AgentSaga(CompensationRegistry registry) {
        this.agentId = UUID.randomUUID().toString();
        this.compensationRegistry = registry;
    }

    /**
     * Create a new saga bound to the given compensation registry.
     */
    public static <T> AgentSaga<T> create(CompensationRegistry registry) {
        return new AgentSaga<>(registry);
    }

    /**
     * Add a step with a compensation factory that runs AFTER the step succeeds.
     * The factory receives the saga context, letting it capture runtime values
     * (e.g. a payment ID generated during execution).
     */
    public AgentSaga<T> step(String name,
                             StepExecutor<T> executor,
                             Function<SagaContext<T>, CompensationCommand> compensationFactory) {
        steps.add(new SagaStep<>(name, executor, compensationFactory));
        return this;
    }

    /**
     * Convenience overload for steps whose compensation is statically known
     * (no runtime data needed).
     */
    public AgentSaga<T> step(String name,
                             StepExecutor<T> executor,
                             CompensationCommand staticCompensation) {
        return step(name, executor, _ctx -> staticCompensation);
    }

    /**
     * Execute all steps sequentially. On any failure, compensate completed
     * steps in reverse order and return a failure result.
     */
    public SagaResult<T> execute(T initialData) {
        SagaContext<T> context = new SagaContext<>(agentId, initialData);

        for (int i = 0; i < steps.size(); i++) {
            SagaStep<T> step = steps.get(i);

            try {
                System.out.println("[SAGA] Executing step " + (i + 1) + "/" + steps.size()
                        + ": " + step.name());

                step.executor().execute(context);

                // Register compensation AFTER success so it can capture runtime state
                CompensationCommand compensation = step.compensationFactory().apply(context);
                if (compensation != null) {
                    compensationRegistry.register(
                            agentId,
                            String.valueOf(i),
                            step.name(),
                            compensation
                    );
                }

            } catch (Exception e) {
                System.err.println("[SAGA] Step failed: " + step.name()
                        + " — " + e.getMessage());
                compensate();
                return SagaResult.failure(agentId, context.getData(), e);
            }
        }

        System.out.println("[SAGA] All " + steps.size() + " steps completed for agent "
                + agentId);

        // Saga succeeded — mark entries as completed (no compensation needed, but keep for audit)
        compensationRegistry.markAllCompleted(agentId);

        return SagaResult.success(agentId, context.getData());
    }

    private void compensate() {
        System.out.println("[SAGA] Compensating all executed steps for agent: " + agentId);
        compensationRegistry.compensateAll(agentId);
    }

    // ── Functional interfaces ──

    @FunctionalInterface
    public interface StepExecutor<T> {
        void execute(SagaContext<T> context) throws Exception;
    }
}
