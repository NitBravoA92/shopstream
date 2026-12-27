package io.github.nitbravoa92.shopstream.inventory;

import io.github.nitbravoa92.shopstream.events.ReleaseStockCommand;
import io.github.nitbravoa92.shopstream.events.ReserveStockCommand;
import io.github.nitbravoa92.shopstream.events.StockRejected;
import io.github.nitbravoa92.shopstream.events.StockReleased;
import io.github.nitbravoa92.shopstream.events.StockReserved;
import io.github.nitbravoa92.shopstream.inventory.domain.StockItem;
import io.github.nitbravoa92.shopstream.inventory.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.inventory.outbox.OutboxRepository;
import io.github.nitbravoa92.shopstream.inventory.persistence.StockItemRepository;
import io.github.nitbravoa92.shopstream.inventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=localhost:1",
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false",
        "shopstream.outbox.relay-enabled=false",
        "management.health.kafka.enabled=false"
})
@Testcontainers
@Transactional
class InventoryReservationTest {

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private EventCodec eventCodec;

    @Autowired
    private StockItemRepository stockItemRepository;

    @Autowired
    private OutboxRepository outboxRepository;

    @Test
    void reservesStockWhenEnoughIsOnHand() {
        handle(new ReserveStockCommand("order-1", "MUG", 2));
        assertThat(quantityOnHand("MUG")).isEqualTo(8);
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(StockReserved.class.getSimpleName()))
                .hasSize(1);
    }

    @Test
    void rejectsWhenQuantityExceedsOnHand() {
        handle(new ReserveStockCommand("order-2", "RARE", 2));
        assertThat(quantityOnHand("RARE")).isEqualTo(1);
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(StockRejected.class.getSimpleName()))
                .singleElement()
                .satisfies(message -> assertThat(message.getPayload()).contains("INSUFFICIENT_STOCK"));
    }

    @Test
    void reserveIsIdempotentForTheSameOrderId() {
        ReserveStockCommand command = new ReserveStockCommand("order-3", "MUG", 2);
        String payload = eventCodec.write(command);
        String eventType = ReserveStockCommand.class.getSimpleName();
        String eventId = UUID.randomUUID().toString();
        inventoryService.handle(eventId, eventType, payload);
        inventoryService.handle(eventId, eventType, payload);
        inventoryService.handle(UUID.randomUUID().toString(), eventType, payload);
        assertThat(quantityOnHand("MUG")).isEqualTo(8);
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(StockReserved.class.getSimpleName()))
                .hasSize(1);
    }

    @Test
    void releaseRestoresReservedQuantityOnce() {
        handle(new ReserveStockCommand("order-4", "MUG", 2));
        String payload = eventCodec.write(new ReleaseStockCommand("order-4"));
        String eventType = ReleaseStockCommand.class.getSimpleName();
        inventoryService.handle(UUID.randomUUID().toString(), eventType, payload);
        inventoryService.handle(UUID.randomUUID().toString(), eventType, payload);
        assertThat(quantityOnHand("MUG")).isEqualTo(10);
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(StockReleased.class.getSimpleName()))
                .hasSize(1);
    }

    private void handle(ReserveStockCommand command) {
        inventoryService.handle(
                UUID.randomUUID().toString(),
                ReserveStockCommand.class.getSimpleName(),
                eventCodec.write(command));
    }

    private int quantityOnHand(String sku) {
        StockItem item = stockItemRepository.findById(sku).orElseThrow();
        return item.getQuantityOnHand();
    }
}
