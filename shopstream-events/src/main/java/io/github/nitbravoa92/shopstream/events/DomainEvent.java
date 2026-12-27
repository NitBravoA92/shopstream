package io.github.nitbravoa92.shopstream.events;

public interface DomainEvent {

    String getOrderId();

    default String getEventType() {
        return getClass().getSimpleName();
    }
}
