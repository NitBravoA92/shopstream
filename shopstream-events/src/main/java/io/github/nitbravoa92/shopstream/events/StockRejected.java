package io.github.nitbravoa92.shopstream.events;

public record StockRejected(String orderId, String reason) implements DomainEvent {

    @Override
    public String getOrderId() {
        return orderId;
    }
}
