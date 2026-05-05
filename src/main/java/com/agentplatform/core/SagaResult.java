package com.agentplatform.core;

/**
 * Result of a saga execution, capturing success/failure state, the final data
 * payload, and any exception that caused a failure.
 *
 * @param <T> the type of the saga data payload
 */
public class SagaResult<T> {

    private final boolean success;
    private final String agentId;
    private final T result;
    private final Exception error;

    private SagaResult(boolean success, String agentId, T result, Exception error) {
        this.success = success;
        this.agentId = agentId;
        this.result = result;
        this.error = error;
    }

    public static <T> SagaResult<T> success(String agentId, T result) {
        return new SagaResult<>(true, agentId, result, null);
    }

    public static <T> SagaResult<T> failure(String agentId, T result, Exception error) {
        return new SagaResult<>(false, agentId, result, error);
    }

    public boolean isSuccess() { return success; }
    public String getAgentId() { return agentId; }
    public T getResult() { return result; }
    public Exception getError() { return error; }

    @Override
    public String toString() {
        return "SagaResult{" +
                "success=" + success +
                ", agentId='" + agentId + '\'' +
                ", error=" + (error != null ? error.getMessage() : "none") +
                '}';
    }
}
