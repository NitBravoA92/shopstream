package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.events.DomainEvent;

public interface Outbox {

    void append(DomainEvent event);

    boolean hasEvent(String orderId, String eventType);
}
