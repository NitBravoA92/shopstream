package io.github.nitbravoa92.shopstream.order.api;

import io.github.nitbravoa92.shopstream.order.domain.Order;

public record OrderResponse(String orderId, String status, String sku, int quantity, long unitPriceMinor) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getOrderId(),
                order.getStatus().name(),
                order.getSku(),
                order.getQuantity(),
                order.getUnitPriceMinor());
    }
}
