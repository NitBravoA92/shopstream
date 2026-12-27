package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.domain.OrderNotFoundException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class InMemoryOrderStore implements OrderStore {

    private final Map<String, Order> orders = new HashMap<>();

    @Override
    public void save(Order order) {
        orders.put(order.getOrderId(), order);
    }

    @Override
    public Order require(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new OrderNotFoundException(orderId);
        }
        return order;
    }

    @Override
    public List<Order> list() {
        return List.copyOf(orders.values());
    }
}
