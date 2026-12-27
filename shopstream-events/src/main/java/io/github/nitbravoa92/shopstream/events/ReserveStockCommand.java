package io.github.nitbravoa92.shopstream.events;

public record ReserveStockCommand(String orderId, String sku, int quantity) implements DomainEvent {

    @Override
    public String getOrderId() {
        return orderId;
    }
}
