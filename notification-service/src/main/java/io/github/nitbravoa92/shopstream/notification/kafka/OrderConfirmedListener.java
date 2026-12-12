package io.github.nitbravoa92.shopstream.notification.kafka;

import io.github.nitbravoa92.shopstream.events.EventHeaders;
import io.github.nitbravoa92.shopstream.events.Topics;
import io.github.nitbravoa92.shopstream.notification.service.NotificationService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderConfirmedListener {

    private final NotificationService notificationService;

    public OrderConfirmedListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = Topics.ORDER_CONFIRMED)
    public void onConfirmed(ConsumerRecord<String, String> record) {
        String eventId = KafkaHeaderReader.required(record, EventHeaders.EVENT_ID);
        String eventType = KafkaHeaderReader.required(record, EventHeaders.EVENT_TYPE);
        notificationService.handle(eventId, eventType, record.value());
    }
}
