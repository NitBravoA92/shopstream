package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.order.domain.Order;

public interface OrderStore {

    void save(Order order);

    Order require(String orderId);
}
