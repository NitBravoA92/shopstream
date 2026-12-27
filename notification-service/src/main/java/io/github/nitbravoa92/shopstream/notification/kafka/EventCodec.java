package io.github.nitbravoa92.shopstream.notification.kafka;

import io.github.nitbravoa92.shopstream.events.DomainEvent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class EventCodec {

    private final JsonMapper jsonMapper;

    public EventCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String write(DomainEvent event) {
        return jsonMapper.writeValueAsString(event);
    }

    public <T> T read(String payload, Class<T> type) {
        return jsonMapper.readValue(payload, type);
    }
}
