package io.github.nitbravoa92.shopstream.inventory.kafka;

import io.github.nitbravoa92.shopstream.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopicConfig {

    @Bean
    NewTopic inventoryCommands() {
        return TopicBuilder.name(Topics.INVENTORY_COMMANDS).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic inventoryReplies() {
        return TopicBuilder.name(Topics.INVENTORY_REPLIES).partitions(1).replicas(1).build();
    }
}
