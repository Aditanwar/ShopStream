# ShopStream: Distributed E-Commerce Order Processing Platform

ShopStream is an enterprise-grade, event-driven distributed e-commerce order processing system built using **Java 21**, **Spring Boot 3**, **Apache Kafka**, and **PostgreSQL** (with database-per-service isolation). It demonstrates real-world software design principles (Clean Architecture, SOLID, DDD-Lite) and robust distributed patterns like eventual consistency, idempotent consumers, dead-letter queues, optimistic locking, and correlation-tracked logging.

---

## 🏗️ Architecture

```mermaid
graph TD
    Client[Client / Postman] -->|HTTP POST/GET| OrderService[Order Service]
    
    subgraph Order Microservice
        OrderService -->|JDBC| OrderDB[(Order DB)]
    end

    OrderService -->|Publish order.placed| KafkaBroker[Kafka Broker]
    
    subgraph Inventory Microservice
        KafkaBroker -->|Subscribe order.placed| InventoryService[Inventory Service]
        InventoryService -->|JDBC / Optimistic Lock| InventoryDB[(Inventory DB)]
        InventoryService -->|Publish inventory.updated| KafkaBroker
        InventoryService -->|Publish inventory.failed| KafkaBroker
    end

    subgraph Notification Microservice
        KafkaBroker -->|Subscribe order.placed| NotificationService[Notification Service]
        NotificationService -->|SMTP| MailServer[JavaMailSender / Maildev]
        NotificationService -->|Retry Failures| NotificationService
        NotificationService -->|DLQ Publish| KafkaBroker
    end

    KafkaBroker -->|Store DLQ events| DLQTopic[notification.dlq]
```

### 🔄 Event Flow Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Customer
    participant OrderService as Order Service
    participant Kafka as Kafka Broker
    participant InventoryService as Inventory Service
    participant NotificationService as Notification Service
    participant SMTP as Mail Server (Maildev)

    Customer->>OrderService: POST /api/v1/orders (OrderRequest)
    OrderService->>OrderService: Validate Request & Add Correlation ID
    OrderService->>OrderService: Save Order (Status: PLACED)
    OrderService->>Kafka: Publish Event (order.placed)
    OrderService-->>Customer: Return OrderResponse (Status: PLACED, 201 Created)
    
    par Async Processing: Inventory
        Kafka->>InventoryService: Consume event (order.placed)
        InventoryService->>InventoryService: Verify & Deduct Stock (Optimistic Locking)
        alt Stock Available
            InventoryService->>Kafka: Publish Event (inventory.updated)
            Kafka->>OrderService: Consume event (inventory.updated)
            OrderService->>OrderService: Update Order Status (CONFIRMED)
        else Stock Insufficient
            InventoryService->>Kafka: Publish Event (inventory.failed)
            Kafka->>OrderService: Consume event (inventory.failed)
            OrderService->>OrderService: Update Order Status (CANCELLED)
        end
    and Async Processing: Notification
        Kafka->>NotificationService: Consume event (order.placed)
        critical Send Email
            NotificationService->>SMTP: Send Confirmation Email
        option SMTP Succeeds
            NotificationService->>NotificationService: Log success as SENT in notification_db
        option SMTP Fails (Retries 3 times, 5s backoff)
            NotificationService->>NotificationService: Retry Send
        option SMTP Permanently Fails
            NotificationService->>NotificationService: Log failure in notification_db
            NotificationService->>Kafka: Forward to DLQ (notification.dlq)
        end
    end
```

---

## 🛠️ Tech Stack & Key Features

- **Microservices & Isolation**: Three independent Spring Boot services, each running on separate ports, with independent lifecycles and dedicated PostgreSQL database schemas (`order_db`, `inventory_db`, `notification_db`).
- **Event-Driven Messaging**: Asynchronous inter-service communication handled via Apache Kafka.
- **Resilience (Retries & DLQ)**: Automated retry policies (3 retries with 5s backoffs) using Spring Kafka `DefaultErrorHandler` and redirection of permanently failed events to `notification.dlq` using `DeadLetterPublishingRecoverer`.
- **Concurrency & Optimistic Locking**: Uses JPA `@Version` optimistic locking on the `Inventory` entity to prevent race conditions on stock updates under high load.
- **Idempotency**: An event tracking table `processed_events` in the Inventory Service ensures that message delivery retries from Kafka do not cause duplicate stock deductions.
- **Correlation ID Tracing**: Integrated request servlet filter `CorrelationIdFilter` assigns trace IDs to incoming requests. Trace IDs are logged via MDC (`%X{correlationId}`) and appended to Kafka event headers, ensuring seamless end-to-end log tracking.
- **Monitoring & API Documentation**: Fully enabled Spring Boot Actuator endpoints (`health`, `metrics`, `prometheus`) and Swagger/OpenAPI documentation.

---

## 📂 Project Structure

Each microservice follows Enterprise Clean Architecture package structures:
```
├── order-service
│   ├── src/main/java/com/shopstream/orderservice
│   │   ├── config          # Kafka, Swagger Configurations
│   │   ├── controller      # REST endpoints (/api/v1/orders)
│   │   ├── dto             # Request/Response Data Objects
│   │   ├── entity          # JPA Entities (Order)
│   │   ├── event           # Kafka Record Events
│   │   ├── exception       # Global Handlers & Custom Exceptions
│   │   ├── kafka           # Event Publishers and Outcome Listeners
│   │   ├── mapper          # MapStruct DTO-Entity Mapper
│   │   ├── repository      # Spring Data JPA Repositories
│   │   ├── service         # Abstractions & Service Implementations
│   │   └── util            # Request Loggers, MDC Filters
│   ├── Dockerfile
│   └── pom.xml
├── inventory-service       # Equivalent structure with Stock Deduct, Optimistic Locking, Seed scripts
├── notification-service    # Equivalent structure with JavaMailSender & Kafka DLQ Error Handler
├── docker-compose.yml      # Multi-container orchestration
├── init-db.sql             # SQL DB Setup script
└── ShopStream.postman_collection.json  # Predefined request tests
```

---

## ⚙️ Getting Started & Deployment

### Prerequisites
- Docker & Docker Compose
- Java 21 (optional, for local builds)
- Maven 3.9+ (optional, for local builds)

### 1. Build and Run via Docker Compose
Run the entire platform including databases, Kafka components, mail servers, and the microservices with a single command from the root folder:
```bash
docker-compose up --build -d
```

### 2. Accessing Services
- **Order Service Swagger UI**: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
- **Order Service API Docs (JSON)**: [http://localhost:8081/v3/api-docs](http://localhost:8081/v3/api-docs)
- **Kafka Control Center / UI**: [http://localhost:8080/](http://localhost:8080/)
- **Maildev SMTP Inbox**: [http://localhost:1080/](http://localhost:1080/) (to inspect sent order confirmation emails)

---

## 📞 API Endpoints

### Order Service (`port 8081`)

| Method | Endpoint | Description | Payload |
| :--- | :--- | :--- | :--- |
| **POST** | `/api/v1/orders` | Place a new order (status `PLACED`, publishes `order.placed` event) | [Sample Order Request](#sample-request) |
| **GET** | `/api/v1/orders/{id}` | Retrieve order details by ID | *None* |
| **GET** | `/api/v1/orders/customer/{customerId}` | Retrieve paginated list of orders placed by customer | *Query Params (page, size)* |
| **GET** | `/api/v1/orders` | Fetch orders filtered by `customerId`, `status` with pagination | *Query Params (customerId, status, page, size)* |

### Monitoring Health Check Endpoints
- **Order Service**: `http://localhost:8081/actuator/health`
- **Inventory Service**: `http://localhost:8082/actuator/health`
- **Notification Service**: `http://localhost:8083/actuator/health`

---

## 🧪 Testing and Verification

### Sample Request
To place an order, send a `POST` request to `http://localhost:8081/api/v1/orders`:
```json
{
  "customerId": 101,
  "productId": 1,
  "quantity": 2,
  "totalPrice": 3999.00
}
```

### Verification Scenarios

1. **Successful Order Flow**:
   - Post an order for Product ID `1` (Nike Shoes, initial stock `100`).
   - Check the Order database: status should update to `CONFIRMED`.
   - Check Maildev Web UI (`http://localhost:1080`): You will see a structured html/text order confirmation email sent to `customer-101@shopstream.com`.

2. **Stock Limit Failure Flow**:
   - Post an order for Product ID `1` with quantity `200`.
   - Inventory Service will log `Insufficient stock` and publish `inventory.failed`.
   - Order Service will receive the event and mark the order status as `CANCELLED`. No email confirmation is triggered.

3. **SMTP Failure and DLQ Verification**:
   - Stop/pause the `maildev` service (`docker-compose stop maildev`).
   - Place a valid order.
   - The Notification Service will consume the `order.placed` event, attempt to send the email, and fail.
   - The `DefaultErrorHandler` will retry transmission 3 times with a 5-second backoff interval (visible in console logs).
   - Once all retries fail, `DeadLetterPublishingRecoverer` automatically serializes and routes the event to the `notification.dlq` Kafka topic.
   - Start `maildev` again (`docker-compose start maildev`) to restore standard service operation.

### Running Local Test Suites
To run unit and integration tests (Postgres & Kafka Testcontainers) inside any service directory:
```bash
mvn clean test
```
