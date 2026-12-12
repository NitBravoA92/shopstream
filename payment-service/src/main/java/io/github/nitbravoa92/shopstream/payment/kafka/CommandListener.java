package io.github.nitbravoa92.shopstream.payment.kafka;

import io.github.nitbravoa92.shopstream.events.EventHeaders;
import io.github.nitbravoa92.shopstream.events.Topics;
import io.github.nitbravoa92.shopstream.payment.service.PaymentService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CommandListener {

    private final PaymentService paymentService;

    public CommandListener(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @KafkaListener(topics = Topics.PAYMENT_COMMANDS)
    public void onCommand(ConsumerRecord<String, String> record) {
        String eventId = KafkaHeaderReader.required(record, EventHeaders.EVENT_ID);
        String eventType = KafkaHeaderReader.required(record, EventHeaders.EVENT_TYPE);
        paymentService.handle(eventId, eventType, record.value());
    }
}
