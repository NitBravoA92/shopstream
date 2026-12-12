package io.github.nitbravoa92.shopstream.events;

public final class Topics {

    public static final String INVENTORY_COMMANDS = "inventory.commands";
    public static final String INVENTORY_REPLIES = "inventory.replies";
    public static final String PAYMENT_COMMANDS = "payment.commands";
    public static final String PAYMENT_REPLIES = "payment.replies";
    public static final String ORDER_CONFIRMED = "order.confirmed";

    private Topics() {
    }

    public static String topicFor(String eventType) {
        return switch (eventType) {
            case "ReserveStockCommand", "ReleaseStockCommand" -> INVENTORY_COMMANDS;
            case "StockReserved", "StockRejected", "StockReleased" -> INVENTORY_REPLIES;
            case "CapturePaymentCommand", "RefundPaymentCommand" -> PAYMENT_COMMANDS;
            case "PaymentCaptured", "PaymentDeclined", "PaymentRefunded" -> PAYMENT_REPLIES;
            case "OrderConfirmed" -> ORDER_CONFIRMED;
            default -> throw new IllegalArgumentException(eventType);
        };
    }
}
