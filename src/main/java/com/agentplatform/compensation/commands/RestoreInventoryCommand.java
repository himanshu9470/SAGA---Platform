package com.agentplatform.compensation.commands;

import com.agentplatform.compensation.CompensationCommand;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Compensation command that restores inventory for a product/SKU.
 * In production, this would call the inventory service to re-add stock.
 */
public class RestoreInventoryCommand implements CompensationCommand {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String productId;
    private final int quantity;

    public RestoreInventoryCommand(String productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    @Override
    public String getType() {
        return "RESTORE_INVENTORY";
    }

    @Override
    public String getPayload() {
        try {
            return MAPPER.writeValueAsString(new Payload(productId, quantity));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize RestoreInventoryCommand", e);
        }
    }

    @Override
    public void execute() {
        // In production: inventoryService.restore(productId, quantity);
        System.out.println("[COMPENSATION] Restoring " + quantity
                + " units of product: " + productId);
    }

    /** Reconstruct from persisted JSON payload. */
    public static RestoreInventoryCommand fromPayload(String json) {
        try {
            Payload p = MAPPER.readValue(json, Payload.class);
            return new RestoreInventoryCommand(p.productId, p.quantity);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize RestoreInventoryCommand", e);
        }
    }

    // ── JSON structure ──

    private static class Payload {
        @JsonProperty("productId")
        public String productId;

        @JsonProperty("quantity")
        public int quantity;

        @JsonCreator
        public Payload(@JsonProperty("productId") String productId,
                       @JsonProperty("quantity") int quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }
}
