package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.order.domain.Order;

import java.util.List;

public interface OrderStore {

    void save(Order order);

    Order require(String orderId);

    List<Order> list();
}
