package io.github.nitbravoa92.shopstream.order.kafka;

import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReplyListener {

    private final ReplyHandler replyHandler;

    public ReplyListener(ReplyHandler replyHandler) {
        this.replyHandler = replyHandler;
    }

    @KafkaListener(topics = {Topics.INVENTORY_REPLIES, Topics.PAYMENT_REPLIES})
    public void onReply(ConsumerRecord<String, String> record) {
        replyHandler.handle(record);
    }
}
