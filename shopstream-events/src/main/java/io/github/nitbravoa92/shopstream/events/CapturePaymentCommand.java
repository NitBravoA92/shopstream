package io.github.nitbravoa92.shopstream.events;

public record CapturePaymentCommand(String orderId, long amountMinor) implements DomainEvent {

    @Override
    public String getOrderId() {
        return orderId;
    }
}
