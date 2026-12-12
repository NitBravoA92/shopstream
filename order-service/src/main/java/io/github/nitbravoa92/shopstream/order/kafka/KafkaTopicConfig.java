package io.github.nitbravoa92.shopstream.order.kafka;

import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopicConfig {

    @Bean
    NewTopic inventoryCommands() {
        return topic(Topics.INVENTORY_COMMANDS);
    }

    @Bean
    NewTopic inventoryReplies() {
        return topic(Topics.INVENTORY_REPLIES);
    }

    @Bean
    NewTopic paymentCommands() {
        return topic(Topics.PAYMENT_COMMANDS);
    }

    @Bean
    NewTopic paymentReplies() {
        return topic(Topics.PAYMENT_REPLIES);
    }

    @Bean
    NewTopic orderConfirmed() {
        return topic(Topics.ORDER_CONFIRMED);
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }
}
