package io.github.nitbravoa92.shopstream.payment.kafka;

import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopicConfig {

    @Bean
    NewTopic paymentCommands() {
        return TopicBuilder.name(Topics.PAYMENT_COMMANDS).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic paymentReplies() {
        return TopicBuilder.name(Topics.PAYMENT_REPLIES).partitions(1).replicas(1).build();
    }
}
