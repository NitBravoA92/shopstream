package io.github.nitbravoa92.shopstream.notification.kafka;

import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopicConfig {

    @Bean
    NewTopic orderConfirmed() {
        return TopicBuilder.name(Topics.ORDER_CONFIRMED).partitions(1).replicas(1).build();
    }
}
