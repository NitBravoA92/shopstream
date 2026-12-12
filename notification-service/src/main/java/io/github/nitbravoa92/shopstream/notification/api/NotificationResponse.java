package io.github.nitbravoa92.shopstream.notification.api;

import io.github.nitbravoa92.shopstream.notification.domain.Notification;

public record NotificationResponse(String orderId, String message) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getOrderId(), notification.getMessage());
    }
}
