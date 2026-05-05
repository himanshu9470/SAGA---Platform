package com.agentplatform.compensation.commands;

import com.agentplatform.compensation.CompensationCommand;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Compensation command that refunds a payment by its ID.
 * In production, this would call a payment gateway's refund API.
 */
public class RefundPaymentCommand implements CompensationCommand {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String paymentId;

    public RefundPaymentCommand(String paymentId) {
        this.paymentId = paymentId;
    }

    @Override
    public String getType() {
        return "REFUND_PAYMENT";
    }

    @Override
    public String getPayload() {
        try {
            return MAPPER.writeValueAsString(new Payload(paymentId));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize RefundPaymentCommand", e);
        }
    }

    @Override
    public void execute() {
        // In production: paymentGateway.refund(paymentId);
        System.out.println("[COMPENSATION] Refunding payment: " + paymentId);
    }

    /** Reconstruct from persisted JSON payload. */
    public static RefundPaymentCommand fromPayload(String json) {
        try {
            Payload p = MAPPER.readValue(json, Payload.class);
            return new RefundPaymentCommand(p.paymentId);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize RefundPaymentCommand", e);
        }
    }

    // ── JSON structure ──

    private static class Payload {
        @JsonProperty("paymentId")
        public String paymentId;

        @JsonCreator
        public Payload(@JsonProperty("paymentId") String paymentId) {
            this.paymentId = paymentId;
        }
    }
}
