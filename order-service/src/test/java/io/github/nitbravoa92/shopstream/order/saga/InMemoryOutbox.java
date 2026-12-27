package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.events.DomainEvent;

import java.util.ArrayList;
import java.util.List;

final class InMemoryOutbox implements Outbox {

    private final List<DomainEvent> appended = new ArrayList<>();

    @Override
    public void append(DomainEvent event) {
        appended.add(event);
    }

    @Override
    public boolean hasEvent(String orderId, String eventType) {
        return appended.stream()
                .anyMatch(event -> event.getOrderId().equals(orderId) && event.getEventType().equals(eventType));
    }

    List<DomainEvent> appended() {
        return List.copyOf(appended);
    }
}
