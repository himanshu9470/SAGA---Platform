package com.agentplatform.core;

import com.agentplatform.compensation.CompensationCommand;
import java.util.function.Function;

/**
 * A single step in a saga, binding a name, executor, and a compensation factory.
 *
 * <p>The compensation factory is invoked AFTER successful step execution, which
 * allows it to capture runtime state (e.g. a payment ID generated during the step).
 * This avoids the serialized-lambda anti-pattern.
 *
 * @param <T> the type of the saga data payload
 */
public record SagaStep<T>(
        String name,
        AgentSaga.StepExecutor<T> executor,
        Function<SagaContext<T>, CompensationCommand> compensationFactory
) {}
