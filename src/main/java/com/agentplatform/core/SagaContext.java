package com.agentplatform.core;

/**
 * Immutable context passed through saga step execution.
 * Carries the agent ID and a mutable data payload that steps can read/write.
 *
 * @param <T> the type of the saga data payload
 */
public class SagaContext<T> {

    private final String agentId;
    private T data;

    public SagaContext(String agentId, T data) {
        this.agentId = agentId;
        this.data = data;
    }

    public String getAgentId() { return agentId; }
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
}
