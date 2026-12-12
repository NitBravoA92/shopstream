package io.github.nitbravoa92.shopstream.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price_minor", nullable = false)
    private long unitPriceMinor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Order() {
    }

    public static Order pending(String orderId, String sku, int quantity, long unitPriceMinor, Instant updatedAt) {
        Order order = new Order();
        order.orderId = orderId;
        order.sku = sku;
        order.quantity = quantity;
        order.unitPriceMinor = unitPriceMinor;
        order.status = OrderStatus.PENDING;
        order.updatedAt = updatedAt;
        return order;
    }

    public void markStockReserved(Instant updatedAt) {
        this.status = OrderStatus.STOCK_RESERVED;
        this.updatedAt = updatedAt;
    }

    public void confirm(Instant updatedAt) {
        this.status = OrderStatus.CONFIRMED;
        this.updatedAt = updatedAt;
    }

    public void cancel(Instant updatedAt) {
        this.status = OrderStatus.CANCELLED;
        this.updatedAt = updatedAt;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getSku() {
        return sku;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getUnitPriceMinor() {
        return unitPriceMinor;
    }

    public long getAmountMinor() {
        return Math.multiplyExact((long) quantity, unitPriceMinor);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
