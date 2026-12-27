package io.github.nitbravoa92.shopstream.order.saga;

import io.github.nitbravoa92.shopstream.events.CapturePaymentCommand;
import io.github.nitbravoa92.shopstream.events.OrderConfirmed;
import io.github.nitbravoa92.shopstream.events.PaymentCaptured;
import io.github.nitbravoa92.shopstream.events.PaymentDeclined;
import io.github.nitbravoa92.shopstream.events.RefundPaymentCommand;
import io.github.nitbravoa92.shopstream.events.ReleaseStockCommand;
import io.github.nitbravoa92.shopstream.events.ReserveStockCommand;
import io.github.nitbravoa92.shopstream.events.StockRejected;
import io.github.nitbravoa92.shopstream.events.StockReleased;
import io.github.nitbravoa92.shopstream.events.StockReserved;
import io.github.nitbravoa92.shopstream.order.domain.Order;
import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class OrderSagaTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T15:00:00Z"), ZoneOffset.UTC);
    private final InMemoryOrderStore orders = new InMemoryOrderStore();
    private final InMemoryOutbox outbox = new InMemoryOutbox();
    private final OrderSaga orderSaga = new OrderSaga(orders, outbox, clock);

    @Test
    void stockReservedThenPaymentCapturedConfirmsAndQueuesCommands() {
        Order order = Order.pending("o-1", "MUG", 2, 1500L, clock.instant());
        orderSaga.start(order);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(outbox.appended()).containsExactly(new ReserveStockCommand("o-1", "MUG", 2));

        orderSaga.onStockReserved(new StockReserved("o-1"));
        orderSaga.onStockReserved(new StockReserved("o-1"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.STOCK_RESERVED);
        assertThat(outbox.appended()).containsExactly(
                new ReserveStockCommand("o-1", "MUG", 2),
                new CapturePaymentCommand("o-1", 3000L));

        orderSaga.onPaymentCaptured(new PaymentCaptured("o-1"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getUpdatedAt()).isEqualTo(clock.instant());
        assertThat(outbox.appended()).containsExactly(
                new ReserveStockCommand("o-1", "MUG", 2),
                new CapturePaymentCommand("o-1", 3000L),
                new OrderConfirmed("o-1", 3000L));
        assertThat(outbox.appended()).noneMatch(RefundPaymentCommand.class::isInstance);
    }

    @Test
    void stockRejectedCancelsTheOrder() {
        Order order = Order.pending("o-2", "RARE", 2, 1000L, clock.instant());
        orderSaga.start(order);
        orderSaga.onStockRejected(new StockRejected("o-2", "INSUFFICIENT_STOCK"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getUpdatedAt()).isEqualTo(clock.instant());
        assertThat(outbox.appended()).containsExactly(new ReserveStockCommand("o-2", "RARE", 2));
    }

    @Test
    void paymentDeclinedReleasesStockThenCancels() {
        Order order = Order.pending("o-3", "MUG", 1, 9000L, clock.instant());
        orderSaga.start(order);
        orderSaga.onStockReserved(new StockReserved("o-3"));
        orderSaga.onPaymentDeclined(new PaymentDeclined("o-3", "LIMIT_EXCEEDED"));
        orderSaga.onPaymentDeclined(new PaymentDeclined("o-3", "LIMIT_EXCEEDED"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.STOCK_RESERVED);
        assertThat(outbox.appended()).containsExactly(
                new ReserveStockCommand("o-3", "MUG", 1),
                new CapturePaymentCommand("o-3", 9000L),
                new ReleaseStockCommand("o-3"));

        orderSaga.onStockReleased(new StockReleased("o-3"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getUpdatedAt()).isEqualTo(clock.instant());
        assertThat(outbox.appended()).noneMatch(RefundPaymentCommand.class::isInstance);
    }
}
