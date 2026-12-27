# ShopStream

Four Spring Boot services and a shared events jar. The order service orchestrates a saga. Inventory and payment participate. Notification stores a row when an order is confirmed. Each state change and its outbound Kafka record commit in one MySQL transaction. A relay publishes the outbox. Consumers ignore a Kafka record they have already applied.

## Modules

| Module | Role | HTTP | MySQL |
| --- | --- | --- | --- |
| shopstream-events | Records and topic names. No Spring. | | |
| order-service | Place-order API, `OrderSaga`, outbox relay | 8081 | `localhost:3309/orderdb` user `order` / `order` |
| inventory-service | Reserve and release stock | 8082, health only | `localhost:3310/inventorydb` user `inventory` / `inventory` |
| payment-service | Capture and refund | 8083, health only | `localhost:3311/paymentdb` user `payment` / `payment` |
| notification-service | Confirmed-order log | 8084 | `localhost:3312/notificationdb` user `notification` / `notification` |

Kafka bootstrap for every service is `localhost:9092`. Schema is Flyway-owned. Hibernate `ddl-auto` is `validate`. `open-in-view` is false.

## Saga

`POST /api/v1/orders` requires HTTP Basic user `buyer` / `buyer-secret`. The body is `{ "sku", "quantity", "unitPriceMinor" }`. The response is `202` with the order id and status `PENDING`. The handler inserts the order and an outbox row for `ReserveStockCommand` in one transaction.

`OutboxRelay` runs with `@Scheduled(fixedDelay = 200)`. Each unpublished row is sent and marked in its own transaction. The Kafka key is the order id. Headers are `event-type`, `order-id`, and `event-id` (the outbox id). The outbox columns are `id`, `event_type`, `payload`, `order_id`, `published_at`.

`GET /api/v1/orders/{orderId}` returns the order. Statuses are `PENDING`, `STOCK_RESERVED`, `CONFIRMED`, `CANCELLED`.

Inventory seed stock is sku `MUG` = 10 and sku `RARE` = 1. Reserve decrements stock when quantity on hand is sufficient and replies `StockReserved`. Otherwise it replies `StockRejected` with `INSUFFICIENT_STOCK` and does not change stock. The reservation is stored by order id, so a second reserve for that order does not decrement again. Release adds the reserved quantity back once.

On `StockReserved` the order becomes `STOCK_RESERVED` and the outbox gets `CapturePaymentCommand` for `quantity * unitPriceMinor`. On `StockRejected` the order becomes `CANCELLED`.

Payment captures when `amountMinor` is at most 5000 and replies `PaymentCaptured`. A larger amount is stored as `DECLINED` with reason `LIMIT_EXCEEDED`. The payment row is unique by order id, so a duplicate capture does not insert a second row. `PaymentCaptured` sets the order to `CONFIRMED` and enqueues `OrderConfirmed`. `PaymentDeclined` enqueues `ReleaseStockCommand`. `StockReleased` then sets `CANCELLED`. Decline happens before confirm, so those paths do not refund. `RefundPaymentCommand` is still consumed: a `CAPTURED` payment becomes `REFUNDED`.

`OrderConfirmed` inserts one notification row (`order_id` unique). Read it with `GET /api/v1/notifications/{orderId}` as `reader` / `reader-secret`.

Consumers insert `event-id` into `processed_inbox` in the same transaction as the state change. A redelivery of that id is a no-op.

## Topics

- `inventory.commands`
- `inventory.replies`
- `payment.commands`
- `payment.replies`
- `order.confirmed`

## Run

`compose.yaml` starts `apache/kafka:3.8.0` and four `mysql:8.4` containers. Host ports are 9092 and 3309-3312. Java processes stay on the host; start them with Maven after the containers are healthy.

Kafka listens on three endpoints. `KAFKA_ADVERTISED_LISTENERS` is `PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092`. A client on the host bootstraps `localhost:9092` and receives `PLAINTEXT_HOST://localhost:9092` in the metadata, so it stays on the published host port. The broker uses the internal `PLAINTEXT` listener for replication. The controller quorum is `1@kafka:29093`.

```
docker compose up -d
docker compose ps
.\mvnw.cmd -pl order-service spring-boot:run
.\mvnw.cmd -pl inventory-service spring-boot:run
.\mvnw.cmd -pl payment-service spring-boot:run
.\mvnw.cmd -pl notification-service spring-boot:run
```

Run each `spring-boot:run` in its own shell.

```
curl -u buyer:buyer-secret -H "Content-Type: application/json" -d "{\"sku\":\"MUG\",\"quantity\":1,\"unitPriceMinor\":1000}" http://localhost:8081/api/v1/orders
curl -u buyer:buyer-secret http://localhost:8081/api/v1/orders/{orderId}
curl -u reader:reader-secret http://localhost:8084/api/v1/notifications/{orderId}
```

`GET /actuator/health` is public on every service. `unitPriceMinor` above 5000 cancels the order and returns the reserved units. `RARE` with quantity 2 is rejected and stock stays at 1.

## Order desk

The React app in `frontend` proxies order calls to port 8081 and notification reads to port 8084. Start compose and all four services, then:

```powershell
cd frontend
npm run dev
```

Open `http://localhost:5174`. The desk signs in as `buyer` for orders and reads the confirmation line as `reader`. A MUG priced at 10.00 should reach `CONFIRMED`. A unit price above 50.00, or two `RARE` items, should reach `CANCELLED`.

## Tests

```
.\mvnw.cmd test
```

Docker must be running. The suite starts its own MySQL and Kafka containers and does not bind host ports 3306 or 1433. `OrderSagaTest` uses an in-memory outbox and a fixed clock. Inventory and payment tests hit MySQL. `ShopStreamFlowTest` starts the other three applications on the same Kafka broker, each with its own MySQL container.
