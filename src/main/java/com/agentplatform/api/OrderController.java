package com.agentplatform.api;

import com.agentplatform.compensation.CompensationRegistry;
import com.agentplatform.compensation.commands.NoOpCommand;
import com.agentplatform.compensation.commands.RefundPaymentCommand;
import com.agentplatform.core.AgentSaga;
import com.agentplatform.core.SagaResult;
import com.agentplatform.llm.IdempotentLLMClient;
import com.agentplatform.model.OrderData;

import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * REST API for triggering order-processing sagas.
 *
 * <p>Usage:
 * <pre>
 * POST /api/orders/process
 * { "orderId": "ORD-456", "amount": 149.99 }
 * </pre>
 */
@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    private final CompensationRegistry registry;
    private final IdempotentLLMClient llmClient;

    public OrderController(CompensationRegistry registry,
                           IdempotentLLMClient llmClient) {
        this.registry = registry;
        this.llmClient = llmClient;
    }

    @PostMapping("/process")
    public Map<String, Object> processOrder(@RequestBody OrderRequest request) {

        OrderData order = new OrderData(request.getOrderId(), request.getAmount());

        AgentSaga<OrderData> saga = AgentSaga.<OrderData>create(registry)

                .step("check-fraud", ctx -> {
                    OrderData d = ctx.getData();
                    String approval = llmClient.call(
                            "You are a fraud detection system. Respond with exactly one word: APPROVED or REJECTED.\n"
                                    + "Order ID: " + d.getOrderId() + ", Amount: $" + d.getAmount(),
                            "fraud-" + d.getOrderId()
                    );
                    d.setApproved(approval.toUpperCase().contains("APPROVED"));
                    if (!d.isApproved()) {
                        throw new RuntimeException("Fraud check rejected — LLM: " + approval);
                    }
                }, NoOpCommand.INSTANCE)

                .step("process-payment", ctx -> {
                    OrderData d = ctx.getData();
                    d.setPaymentId("PAY-" + System.currentTimeMillis());
                    System.out.println("[API] Charging $" + d.getAmount() + " → " + d.getPaymentId());

                    if ("ORD-FAIL".equals(d.getOrderId())) {
                        throw new RuntimeException("Payment declined by bank");
                    }
                }, ctx -> new RefundPaymentCommand(ctx.getData().getPaymentId()))

                .step("send-confirmation", ctx -> {
                    System.out.println("[API] Sending confirmation for " + ctx.getData().getOrderId());
                }, NoOpCommand.INSTANCE);

        SagaResult<OrderData> result = saga.execute(order);

        // Build response (LinkedHashMap allows null values unlike Map.of)
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", result.isSuccess());
        response.put("agentId", result.getAgentId());
        response.put("orderId", result.getResult().getOrderId());
        response.put("paymentId", result.getResult().getPaymentId());
        response.put("error", result.getError() != null ? result.getError().getMessage() : null);
        return response;
    }

    // ── Request DTO ──

    public static class OrderRequest {
        private String orderId;
        private double amount;

        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
    }
}
