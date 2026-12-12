package io.github.nitbravoa92.shopstream.order.kafka;

import io.github.nitbravoa92.shopstream.events.CapturePaymentCommand;
import io.github.nitbravoa92.shopstream.events.ReserveStockCommand;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class EventJsonTest {

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    @Test
    void commandRoundTripsAndExposesEventType() {
        ReserveStockCommand command = new ReserveStockCommand("o-1", "MUG", 2);
        assertThat(command.getEventType()).isEqualTo("ReserveStockCommand");
        assertThat(command.getOrderId()).isEqualTo("o-1");
        String payload = jsonMapper.writeValueAsString(command);
        assertThat(jsonMapper.readValue(payload, ReserveStockCommand.class)).isEqualTo(command);

        CapturePaymentCommand capture = new CapturePaymentCommand("o-1", 3000L);
        assertThat(capture.getEventType()).isEqualTo("CapturePaymentCommand");
        assertThat(jsonMapper.readValue(jsonMapper.writeValueAsString(capture), CapturePaymentCommand.class)).isEqualTo(capture);
    }
}
