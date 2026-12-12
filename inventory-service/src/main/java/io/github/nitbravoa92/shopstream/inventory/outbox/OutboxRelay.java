package io.github.nitbravoa92.shopstream.inventory.outbox;

import io.github.nitbravoa92.shopstream.events.EventHeaders;
import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "shopstream.outbox", name = "relay-enabled", matchIfMissing = true)
public class OutboxRelay {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public OutboxRelay(OutboxRepository outboxRepository,
                       KafkaTemplate<String, String> kafkaTemplate,
                       PlatformTransactionManager transactionManager,
                       Clock clock) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Scheduled(fixedDelay = 200)
    public void relay() {
        List<String> ids = outboxRepository.findUnpublishedIds();
        for (String id : ids) {
            transactionTemplate.executeWithoutResult(status -> publish(id));
        }
    }

    private void publish(String id) {
        OutboxMessage message = outboxRepository.lockById(id).orElseThrow();
        if (message.isPublished()) {
            return;
        }
        String eventType = message.getEventType();
        String orderId = message.getOrderId();
        ProducerRecord<String, String> record = new ProducerRecord<>(
                Topics.topicFor(eventType),
                orderId,
                message.getPayload());
        record.headers().add(EventHeaders.EVENT_TYPE, eventType.getBytes(StandardCharsets.UTF_8));
        record.headers().add(EventHeaders.ORDER_ID, orderId.getBytes(StandardCharsets.UTF_8));
        record.headers().add(EventHeaders.EVENT_ID, message.getId().getBytes(StandardCharsets.UTF_8));
        kafkaTemplate.send(record).join();
        message.markPublished(clock.instant());
    }
}
