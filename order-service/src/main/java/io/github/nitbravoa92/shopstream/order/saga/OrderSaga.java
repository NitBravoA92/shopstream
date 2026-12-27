package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.events.CapturePaymentCommand;
import io.github.nitbravoa92.shopstream.events.OrderConfirmed;
import io.github.nitbravoa92.shopstream.events.PaymentCaptured;
import io.github.nitbravoa92.shopstream.events.PaymentDeclined;
import io.github.nitbravoa92.shopstream.events.PaymentRefunded;
import io.github.nitbravoa92.shopstream.events.ReleaseStockCommand;
import io.github.nitbravoa92.shopstream.events.ReserveStockCommand;
import io.github.nitbravoa92.shopstream.events.StockRejected;
import io.github.nitbravoa92.shopstream.events.StockReleased;
import io.github.nitbravoa92.shopstream.events.StockReserved;
import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class OrderSaga {

    private final OrderStore orders;
    private final Outbox outbox;
    private final Clock clock;

    public OrderSaga(OrderStore orders, Outbox outbox, Clock clock) {
        this.orders = orders;
        this.outbox = outbox;
        this.clock = clock;
    }

    public Order start(Order order) {
        orders.save(order);
        outbox.append(new ReserveStockCommand(order.getOrderId(), order.getSku(), order.getQuantity()));
        return order;
    }

    public void onStockReserved(StockReserved event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }
        order.markStockReserved(clock.instant());
        orders.save(order);
        outbox.append(new CapturePaymentCommand(order.getOrderId(), order.getAmountMinor()));
    }

    public void onStockRejected(StockRejected event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.PENDING) {
            return;
        }
        order.cancel(clock.instant());
        orders.save(order);
    }

    public void onPaymentCaptured(PaymentCaptured event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.STOCK_RESERVED) {
            return;
        }
        if (outbox.hasEvent(order.getOrderId(), ReleaseStockCommand.class.getSimpleName())) {
            return;
        }
        order.confirm(clock.instant());
        orders.save(order);
        outbox.append(new OrderConfirmed(order.getOrderId(), order.getAmountMinor()));
    }

    public void onPaymentDeclined(PaymentDeclined event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.STOCK_RESERVED) {
            return;
        }
        String eventType = ReleaseStockCommand.class.getSimpleName();
        if (outbox.hasEvent(order.getOrderId(), eventType)) {
            return;
        }
        outbox.append(new ReleaseStockCommand(order.getOrderId()));
    }

    public void onStockReleased(StockReleased event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.STOCK_RESERVED) {
            return;
        }
        order.cancel(clock.instant());
        orders.save(order);
    }

    public void onPaymentRefunded(PaymentRefunded event) {
        Order order = orders.require(event.getOrderId());
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            return;
        }
        order.cancel(clock.instant());
        orders.save(order);
    }
}
