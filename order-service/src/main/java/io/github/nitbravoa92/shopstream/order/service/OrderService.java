package io.github.nitbravoa92.shopstream.order.service;

import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.saga.OrderSaga;
import io.github.nitbravoa92.shopstream.order.saga.OrderStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderSaga orderSaga;
    private final OrderStore orderStore;
    private final Clock clock;

    public OrderService(OrderSaga orderSaga, OrderStore orderStore, Clock clock) {
        this.orderSaga = orderSaga;
        this.orderStore = orderStore;
        this.clock = clock;
    }

    @Transactional
    public Order place(String sku, int quantity, long unitPriceMinor) {
        String orderId = UUID.randomUUID().toString();
        Order order = Order.pending(orderId, sku, quantity, unitPriceMinor, clock.instant());
        return orderSaga.start(order);
    }

    @Transactional(readOnly = true)
    public Order get(String orderId) {
        return orderStore.require(orderId);
    }
}
