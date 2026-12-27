package io.github.nitbravoa92.shopstream.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(nullable = false, length = 512)
    private String message;

    protected Notification() {
    }

    public static Notification confirmed(String orderId, long amountMinor) {
        Notification notification = new Notification();
        notification.orderId = orderId;
        notification.message = "Order " + orderId + " confirmed for " + amountMinor;
        return notification;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getMessage() {
        return message;
    }
}
