package io.github.nitbravoa92.shopstream.order.api;

import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;

public record CodedLabel(String code, String label) {

    public static CodedLabel from(OrderStatus status) {
        return new CodedLabel(status.name(), status.label());
    }
}
