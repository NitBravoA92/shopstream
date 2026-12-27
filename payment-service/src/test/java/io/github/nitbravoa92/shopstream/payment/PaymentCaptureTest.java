package io.github.nitbravoa92.shopstream.payment;

import io.github.nitbravoa92.shopstream.events.CapturePaymentCommand;
import io.github.nitbravoa92.shopstream.events.PaymentCaptured;
import io.github.nitbravoa92.shopstream.events.PaymentDeclined;
import io.github.nitbravoa92.shopstream.events.PaymentRefunded;
import io.github.nitbravoa92.shopstream.events.RefundPaymentCommand;
import io.github.nitbravoa92.shopstream.payment.domain.Payment;
import io.github.nitbravoa92.shopstream.payment.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.payment.outbox.OutboxRepository;
import io.github.nitbravoa92.shopstream.payment.persistence.PaymentRepository;
import io.github.nitbravoa92.shopstream.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=localhost:1",
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false",
        "shopstream.outbox.relay-enabled=false",
        "management.health.kafka.enabled=false"
})
@Testcontainers
@Transactional
class PaymentCaptureTest {

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private EventCodec eventCodec;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OutboxRepository outboxRepository;

    @Test
    void amount1000CapturesAndAmount9000Declines() {
        handle(new CapturePaymentCommand("order-low", 1000L));
        handle(new CapturePaymentCommand("order-high", 9000L));

        Payment captured = paymentRepository.findById("order-low").orElseThrow();
        assertThat(captured.isCaptured()).isTrue();
        assertThat(captured.getAmountMinor()).isEqualTo(1000L);

        Payment declined = paymentRepository.findById("order-high").orElseThrow();
        assertThat(declined.isDeclined()).isTrue();
        assertThat(declined.getReason()).isEqualTo("LIMIT_EXCEEDED");

        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getOrderId().equals("order-low"))
                .singleElement()
                .satisfies(message -> assertThat(message.getEventType()).isEqualTo(PaymentCaptured.class.getSimpleName()));
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getOrderId().equals("order-high"))
                .singleElement()
                .satisfies(message -> {
                    assertThat(message.getEventType()).isEqualTo(PaymentDeclined.class.getSimpleName());
                    assertThat(message.getPayload()).contains("LIMIT_EXCEEDED");
                });
    }

    @Test
    void duplicateCaptureDoesNotCreateTwoRows() {
        String payload = eventCodec.write(new CapturePaymentCommand("order-dup", 1000L));
        String eventType = CapturePaymentCommand.class.getSimpleName();
        String eventId = UUID.randomUUID().toString();
        paymentService.handle(eventId, eventType, payload);
        paymentService.handle(eventId, eventType, payload);
        paymentService.handle(UUID.randomUUID().toString(), eventType, payload);
        assertThat(paymentRepository.findAll()).hasSize(1);
        assertThat(paymentRepository.findById("order-dup").orElseThrow().isCaptured()).isTrue();
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(PaymentCaptured.class.getSimpleName()))
                .hasSize(1);
    }

    @Test
    void refundMarksCapturedPaymentRefunded() {
        handle(new CapturePaymentCommand("order-refund", 1000L));
        paymentService.handle(
                UUID.randomUUID().toString(),
                RefundPaymentCommand.class.getSimpleName(),
                eventCodec.write(new RefundPaymentCommand("order-refund")));
        Payment payment = paymentRepository.findById("order-refund").orElseThrow();
        assertThat(payment.isRefunded()).isTrue();
        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(outboxRepository.findAll())
                .filteredOn(message -> message.getEventType().equals(PaymentRefunded.class.getSimpleName()))
                .hasSize(1);
    }

    private void handle(CapturePaymentCommand command) {
        paymentService.handle(
                UUID.randomUUID().toString(),
                CapturePaymentCommand.class.getSimpleName(),
                eventCodec.write(command));
    }
}
