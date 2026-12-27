package io.github.nitbravoa92.shopstream.inventory.kafka;

import io.github.nitbravoa92.shopstream.events.EventHeaders;
import io.github.nitbravoa92.shopstream.events.Topics;
import io.github.nitbravoa92.shopstream.inventory.service.InventoryService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CommandListener {

    private final InventoryService inventoryService;

    public CommandListener(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @KafkaListener(topics = Topics.INVENTORY_COMMANDS)
    public void onCommand(ConsumerRecord<String, String> record) {
        String eventId = KafkaHeaderReader.required(record, EventHeaders.EVENT_ID);
        String eventType = KafkaHeaderReader.required(record, EventHeaders.EVENT_TYPE);
        inventoryService.handle(eventId, eventType, record.value());
    }
}
