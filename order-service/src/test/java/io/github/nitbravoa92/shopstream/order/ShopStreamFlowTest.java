package io.github.nitbravoa92.shopstream.order;

import io.github.nitbravoa92.shopstream.inventory.InventoryServiceApplication;
import io.github.nitbravoa92.shopstream.inventory.persistence.StockItemRepository;
import io.github.nitbravoa92.shopstream.notification.NotificationServiceApplication;
import io.github.nitbravoa92.shopstream.notification.domain.Notification;
import io.github.nitbravoa92.shopstream.notification.persistence.NotificationRepository;
import io.github.nitbravoa92.shopstream.order.api.OrderResponse;
import io.github.nitbravoa92.shopstream.order.api.PlaceOrderRequest;
import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;
import io.github.nitbravoa92.shopstream.order.persistence.OrderRepository;
import io.github.nitbravoa92.shopstream.payment.PaymentServiceApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.mysql.MySQLContainer;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ShopStreamFlowTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.0");

    @Container
    static final MySQLContainer ORDER_DB = new MySQLContainer("mysql:8.4");

    @Container
    static final MySQLContainer INVENTORY_DB = new MySQLContainer("mysql:8.4");

    @Container
    static final MySQLContainer PAYMENT_DB = new MySQLContainer("mysql:8.4");

    @Container
    static final MySQLContainer NOTIFICATION_DB = new MySQLContainer("mysql:8.4");

    private static ConfigurableApplicationContext inventory;
    private static ConfigurableApplicationContext payment;
    private static ConfigurableApplicationContext notification;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", ORDER_DB::getJdbcUrl);
        registry.add("spring.datasource.username", ORDER_DB::getUsername);
        registry.add("spring.datasource.password", ORDER_DB::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.kafka.consumer.group-id", () -> "order-service");
        registry.add("spring.kafka.consumer.auto-offset-reset", () -> "earliest");
        registry.add("spring.application.name", () -> "order-service");
        registry.add("spring.flyway.locations", () -> "classpath:db/order");
    }

    @BeforeAll
    static void startParticipants() {
        String brokers = KAFKA.getBootstrapServers();
        inventory = start(InventoryServiceApplication.class, INVENTORY_DB, "inventory-service", "classpath:db/inventory", brokers);
        payment = start(PaymentServiceApplication.class, PAYMENT_DB, "payment-service", "classpath:db/payment", brokers);
        notification = start(NotificationServiceApplication.class, NOTIFICATION_DB, "notification-service", "classpath:db/notification", brokers);
    }

    @AfterAll
    static void stopParticipants() {
        close(notification);
        close(payment);
        close(inventory);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    @Timeout(value = 2, unit = TimeUnit.MINUTES)
    void confirmsWithinLimitDeclinesOverLimitAndRejectsOversell() {
        TestRestTemplate buyer = restTemplate.withBasicAuth("buyer", "buyer-secret");

        String confirmedId = place(buyer, "MUG", 1, 1000L);
        await().atMost(Duration.ofSeconds(40)).pollInterval(Duration.ofMillis(200)).untilAsserted(() -> {
            assertThat(orderRepository.findById(confirmedId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CONFIRMED);
            Notification stored = notification.getBean(NotificationRepository.class).findById(confirmedId).orElse(null);
            assertThat(stored).isNotNull();
            assertThat(stored.getMessage()).isEqualTo("Order " + confirmedId + " confirmed for 1000");
        });
        assertThat(quantityOnHand("MUG")).isEqualTo(9);

        int onHand = quantityOnHand("MUG");
        String declinedId = place(buyer, "MUG", 1, 9000L);
        await().atMost(Duration.ofSeconds(40)).pollInterval(Duration.ofMillis(200)).untilAsserted(() -> {
            assertThat(orderRepository.findById(declinedId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(quantityOnHand("MUG")).isEqualTo(onHand);
        });
        assertThat(notification.getBean(NotificationRepository.class).findById(declinedId)).isEmpty();

        String rejectedId = place(buyer, "RARE", 2, 1000L);
        await().atMost(Duration.ofSeconds(40)).pollInterval(Duration.ofMillis(200)).untilAsserted(() ->
                assertThat(orderRepository.findById(rejectedId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED));
        assertThat(quantityOnHand("RARE")).isEqualTo(1);
        assertThat(port).isPositive();
    }

    private String place(TestRestTemplate buyer, String sku, int quantity, long unitPriceMinor) {
        ResponseEntity<OrderResponse> response = buyer.postForEntity(
                "/api/v1/orders",
                new PlaceOrderRequest(sku, quantity, unitPriceMinor),
                OrderResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(OrderStatus.PENDING.name());
        assertThat(response.getBody().statusLabel()).isEqualTo("Pending");
        return response.getBody().orderId();
    }

    private static int quantityOnHand(String sku) {
        return inventory.getBean(StockItemRepository.class).findById(sku).orElseThrow().getQuantityOnHand();
    }

    private static ConfigurableApplicationContext start(Class<?> application, MySQLContainer database, String groupId, String flywayLocation, String brokers) {
        database.start();
        return new SpringApplicationBuilder(application)
                .bannerMode(org.springframework.boot.Banner.Mode.OFF)
                .run(
                        "--spring.application.name=" + groupId,
                        "--server.port=0",
                        "--spring.datasource.url=" + database.getJdbcUrl(),
                        "--spring.datasource.username=" + database.getUsername(),
                        "--spring.datasource.password=" + database.getPassword(),
                        "--spring.flyway.locations=" + flywayLocation,
                        "--spring.kafka.bootstrap-servers=" + brokers,
                        "--spring.kafka.consumer.group-id=" + groupId,
                        "--spring.kafka.consumer.auto-offset-reset=earliest",
                        "--spring.jmx.enabled=false");
    }

    private static void close(ConfigurableApplicationContext context) {
        if (context != null) {
            SpringApplication.exit(context);
            context.close();
        }
    }
}
