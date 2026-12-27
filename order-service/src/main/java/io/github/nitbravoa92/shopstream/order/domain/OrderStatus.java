package io.github.nitbravoa92.shopstream.order.domain;

public enum OrderStatus {
    PENDING("Pending"),
    STOCK_RESERVED("Stock reserved"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
