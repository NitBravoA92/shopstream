package io.github.nitbravoa92.shopstream.events;

public record StockReleased(String orderId) implements DomainEvent {

    @Override
    public String getOrderId() {
        return orderId;
    }
}
