<div align="center">
  <img src="assets/Screenshot%202026-05-05%20102952.png" alt="Agent Saga Platform Banner" width="100%">
  <br><br>
  <img src="assets/Screenshot%202026-05-05%20103005.png" alt="Agent Saga Platform Screenshot" width="100%">
</div>

# Agent Saga Platform

**Agent Saga Platform** is a highly scalable, intelligent framework built on **Spring Boot** and **Java 21 Virtual Threads**. It is designed to orchestrate Large Language Model (LLM) agents using the robust **Saga Pattern**, ensuring distributed transaction reliability and automatic state compensation across interconnected AI systems.

## 🚀 Key Features

* **🤖 Agent Orchestration via Saga Pattern:** Define linear or complex sequences of operations across distributed AI agents with built-in fault tolerance.
* **⏪ Automatic State Compensation:** Built-in LIFO rollback mechanisms on step failure. If an agent encounters an error or rejects a request, all previously completed steps are safely compensated to maintain system consistency.
* **💾 Persistent Reliability:** Uses MySQL (via JPA/Flyway) to securely persist compensation commands. Agent states and rollback procedures survive process restarts.
* **🧠 Seamless LLM Integration:** Integrates effortlessly with local or remote LLMs (e.g., Ollama, `phi3:mini`) for dynamic decision-making. 
* **⚡ High-Performance Concurrency:** Leverages Java 21 Virtual Threads for lightweight, high-throughput, and non-blocking asynchronous workflows.
* **🛡️ Idempotent Operations:** Built-in idempotent LLM client integrations powered by Redis caching to prevent duplicate prompt processing.

## 🛠️ Tech Stack

* **Core Framework:** Java 21 (Virtual Threads), Spring Boot 3.2
* **Database & ORM:** MySQL 8, Spring Data JPA, Hibernate
* **Schema Migrations:** Flyway
* **State & Caching:** Redis
* **AI Models Integration:** Ollama

## 📦 Project Structure

* `api/`: REST Controllers for external interactions (e.g., triggering order-processing sagas).
* `core/`: The core Saga orchestration engine (`AgentSaga`, `SagaStep`, `SagaContext`).
* `compensation/`: Logic for registering and executing compensation commands using a persistent registry.
* `llm/`: LLM client wrappers, including idempotent execution decorators.
* `model/`: Shared data structures and domain objects.
* `demo/`: Demonstration modules and example implementations.

## 🏁 Getting Started

### Prerequisites

* Java 21+
* Maven
* Docker (for Redis and MySQL)
* Ollama (with the `phi3:mini` model pulled locally)

### Setup & Run

1. **Start Infrastructure Services:**
   Ensure your MySQL and Redis instances are running (you can use the included `docker-compose.yml` if available).
   ```bash
   docker-compose up -d
   ```

2. **Configure Application Properties:**
   Verify your database credentials and Redis configurations in `src/main/resources/application.properties`.

3. **Start Ollama:**
   Ensure your local Ollama server is running with the specified model:
   ```bash
   ollama run phi3:mini
   ```

4. **Run the Application:**
   Start the Spring Boot application using Maven:
   ```bash
   mvn spring-boot:run
   ```

## 💻 Example Usage (Order Processing API)

The platform comes with a built-in demonstration API for processing orders, combining LLM fraud detection with simulated payment processing and compensation.

**Trigger a Saga Execution:**

```bash
curl -X POST http://localhost:8080/api/orders/process \
-H "Content-Type: application/json" \
-d '{"orderId": "ORD-12345", "amount": 149.99}'
```

**Workflow:**
1. **Fraud Check:** Uses the LLM to analyze the order and intelligently approve or reject it.
2. **Process Payment:** Generates a payment ID. Registers a `RefundPaymentCommand` for future compensation.
3. **Send Confirmation:** Finalizes the workflow.
*If the payment fails, the Saga engine will automatically execute the registered refund compensation.*

---
*Built for the future of distributed intelligent agents.*
