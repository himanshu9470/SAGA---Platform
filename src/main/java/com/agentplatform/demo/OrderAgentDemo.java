package com.agentplatform.demo;

import com.agentplatform.compensation.CompensationRegistry;
import com.agentplatform.compensation.commands.NoOpCommand;
import com.agentplatform.compensation.commands.RefundPaymentCommand;
import com.agentplatform.core.AgentSaga;
import com.agentplatform.core.SagaResult;
import com.agentplatform.llm.IdempotentLLMClient;
import com.agentplatform.model.OrderData;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.Nullable;

/**
 * Spring Boot application that:
 * <ol>
 *   <li>Runs a demo order saga on startup</li>
 *   <li>Exposes REST API at {@code /api/orders/process}</li>
 *   <li>Serves the web dashboard at {@code /}</li>
 * </ol>
 *
 * <p>Run with: {@code mvn spring-boot:run}
 * <br>Dashboard: {@code http://localhost:8080}
 */
@SpringBootApplication
@ComponentScan(basePackages = "com.agentplatform")
@EntityScan(basePackages = "com.agentplatform")
public class OrderAgentDemo {

    public static void main(String[] args) {
        SpringApplication.run(OrderAgentDemo.class, args);
    }

    @Bean
    public IdempotentLLMClient llmClient(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.model}") String model,
            @Nullable StringRedisTemplate redis) {
        return new IdempotentLLMClient(baseUrl, model, redis);
    }

    @Bean
    public CommandLineRunner demo(CompensationRegistry registry,
                                  IdempotentLLMClient llm) {
        return args -> {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("  AGENT SAGA PLATFORM — Starting Demo");
            System.out.println("=".repeat(60) + "\n");

            // ── Run a demo saga ──

            OrderData order = new OrderData("ORD-123", 99.99);

            AgentSaga<OrderData> saga = AgentSaga.<OrderData>create(registry)

                    .step("check-fraud", ctx -> {
                        OrderData d = ctx.getData();
                        String approval = llm.call(
                                "You are a fraud detection system. Respond with exactly one word: APPROVED or REJECTED.\n"
                                        + "Order ID: " + d.getOrderId() + ", Amount: $" + d.getAmount(),
                                "fraud-" + d.getOrderId()
                        );
                        d.setApproved(approval.toUpperCase().contains("APPROVED"));
                        if (!d.isApproved()) {
                            throw new RuntimeException("Fraud check rejected — LLM: " + approval);
                        }
                        System.out.println("[DEMO] Fraud check passed ✓");
                    }, NoOpCommand.INSTANCE)

                    .step("process-payment", ctx -> {
                        OrderData d = ctx.getData();
                        d.setPaymentId("PAY-" + System.currentTimeMillis());
                        System.out.println("[DEMO] Charging $" + d.getAmount()
                                + " → " + d.getPaymentId());
                    }, ctx -> new RefundPaymentCommand(ctx.getData().getPaymentId()))

                    .step("send-confirmation", ctx -> {
                        System.out.println("[DEMO] Sending confirmation for "
                                + ctx.getData().getOrderId());
                    }, NoOpCommand.INSTANCE);

            SagaResult<OrderData> result = saga.execute(order);

            // ── Report ──
            System.out.println("\n" + "-".repeat(60));
            if (result.isSuccess()) {
                System.out.println("✅ DEMO SAGA SUCCEEDED");
                System.out.println("   Order:   " + result.getResult().getOrderId());
                System.out.println("   Payment: " + result.getResult().getPaymentId());
            } else {
                System.out.println("❌ DEMO SAGA FAILED: " + result.getError().getMessage());
            }
            System.out.println("-".repeat(60));
            System.out.println("\n🌐 Dashboard:  http://localhost:8080");
            System.out.println("📡 REST API:   POST http://localhost:8080/api/orders/process");
            System.out.println("📋 Comp. log:  GET  http://localhost:8080/api/compensations\n");
        };
    }
}
