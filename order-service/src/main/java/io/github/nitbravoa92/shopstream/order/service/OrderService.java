package io.github.nitbravoa92.shopstream.order.service;

import io.github.nitbravoa92.shopstream.order.api.CountBucket;
import io.github.nitbravoa92.shopstream.order.api.OrderSummary;
import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;
import io.github.nitbravoa92.shopstream.order.saga.OrderSaga;
import io.github.nitbravoa92.shopstream.order.saga.OrderStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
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

    @Transactional(readOnly = true)
    public List<Order> list() {
        return orderStore.list().stream()
                .sorted(Comparator.comparing(Order::getUpdatedAt).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderSummary summarize() {
        List<Order> orders = orderStore.list();
        List<CountBucket> byStatus = Arrays.stream(OrderStatus.values())
                .map(status -> new CountBucket(status.name(), status.label(),
                        orders.stream().filter(order -> order.getStatus() == status).count()))
                .toList();
        return new OrderSummary(byStatus, orders.size());
    }
}
