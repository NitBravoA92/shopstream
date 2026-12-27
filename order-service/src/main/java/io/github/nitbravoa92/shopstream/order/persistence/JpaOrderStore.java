package io.github.nitbravoa92.shopstream.order.persistence;

import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.domain.OrderNotFoundException;
import io.github.nitbravoa92.shopstream.order.saga.OrderStore;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JpaOrderStore implements OrderStore {

    private final OrderRepository orderRepository;

    public JpaOrderStore(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public void save(Order order) {
        orderRepository.save(order);
    }

    @Override
    public Order require(String orderId) {
        return orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    @Override
    public List<Order> list() {
        return orderRepository.findAll();
    }
}
