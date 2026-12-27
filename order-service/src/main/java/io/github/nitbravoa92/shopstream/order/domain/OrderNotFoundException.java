package io.github.nitbravoa92.shopstream.order.domain;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderId) {
        super(orderId);
    }
}
