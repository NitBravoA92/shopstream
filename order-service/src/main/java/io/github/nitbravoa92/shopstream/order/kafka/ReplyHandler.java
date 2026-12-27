package io.github.nitbravoa92.shopstream.order.kafka;

import io.github.nitbravoa92.shopstream.events.EventHeaders;
import io.github.nitbravoa92.shopstream.events.PaymentCaptured;
import io.github.nitbravoa92.shopstream.events.PaymentDeclined;
import io.github.nitbravoa92.shopstream.events.PaymentRefunded;
import io.github.nitbravoa92.shopstream.events.StockRejected;
import io.github.nitbravoa92.shopstream.events.StockReleased;
import io.github.nitbravoa92.shopstream.events.StockReserved;
import io.github.nitbravoa92.shopstream.order.inbox.Inbox;
import io.github.nitbravoa92.shopstream.order.saga.OrderSaga;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReplyHandler {

    private final Inbox inbox;
    private final EventCodec eventCodec;
    private final OrderSaga orderSaga;

    public ReplyHandler(Inbox inbox, EventCodec eventCodec, OrderSaga orderSaga) {
        this.inbox = inbox;
        this.eventCodec = eventCodec;
        this.orderSaga = orderSaga;
    }

    @Transactional
    public void handle(ConsumerRecord<String, String> record) {
        String eventId = KafkaHeaderReader.required(record, EventHeaders.EVENT_ID);
        if (!inbox.markProcessed(eventId)) {
            return;
        }
        String eventType = KafkaHeaderReader.required(record, EventHeaders.EVENT_TYPE);
        String payload = record.value();
        if (StockReserved.class.getSimpleName().equals(eventType)) {
            orderSaga.onStockReserved(eventCodec.read(payload, StockReserved.class));
            return;
        }
        if (StockRejected.class.getSimpleName().equals(eventType)) {
            orderSaga.onStockRejected(eventCodec.read(payload, StockRejected.class));
            return;
        }
        if (StockReleased.class.getSimpleName().equals(eventType)) {
            orderSaga.onStockReleased(eventCodec.read(payload, StockReleased.class));
            return;
        }
        if (PaymentCaptured.class.getSimpleName().equals(eventType)) {
            orderSaga.onPaymentCaptured(eventCodec.read(payload, PaymentCaptured.class));
            return;
        }
        if (PaymentDeclined.class.getSimpleName().equals(eventType)) {
            orderSaga.onPaymentDeclined(eventCodec.read(payload, PaymentDeclined.class));
            return;
        }
        if (PaymentRefunded.class.getSimpleName().equals(eventType)) {
            orderSaga.onPaymentRefunded(eventCodec.read(payload, PaymentRefunded.class));
            return;
        }
        throw new IllegalArgumentException(eventType);
    }
}
