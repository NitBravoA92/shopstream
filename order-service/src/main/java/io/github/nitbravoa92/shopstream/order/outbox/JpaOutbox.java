package io.github.nitbravoa92.shopstream.order.outbox;

import io.github.nitbravoa92.shopstream.events.DomainEvent;
import io.github.nitbravoa92.shopstream.order.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.order.saga.Outbox;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class JpaOutbox implements Outbox {

    private final OutboxRepository outboxRepository;
    private final EventCodec eventCodec;

    public JpaOutbox(OutboxRepository outboxRepository, EventCodec eventCodec) {
        this.outboxRepository = outboxRepository;
        this.eventCodec = eventCodec;
    }

    @Override
    public void append(DomainEvent event) {
        String eventType = event.getEventType();
        outboxRepository.save(OutboxMessage.unpublished(
                UUID.randomUUID().toString(),
                eventType,
                eventCodec.write(event),
                event.getOrderId()));
    }

    @Override
    public boolean hasEvent(String orderId, String eventType) {
        return outboxRepository.existsByOrderIdAndEventType(orderId, eventType);
    }
}
