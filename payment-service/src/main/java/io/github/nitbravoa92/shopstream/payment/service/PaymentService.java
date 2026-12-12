package io.github.nitbravoa92.shopstream.payment.service;

import io.github.nitbravoa92.shopstream.events.CapturePaymentCommand;
import io.github.nitbravoa92.shopstream.events.DomainEvent;
import io.github.nitbravoa92.shopstream.events.PaymentCaptured;
import io.github.nitbravoa92.shopstream.events.PaymentDeclined;
import io.github.nitbravoa92.shopstream.events.PaymentRefunded;
import io.github.nitbravoa92.shopstream.events.RefundPaymentCommand;
import io.github.nitbravoa92.shopstream.payment.domain.Payment;
import io.github.nitbravoa92.shopstream.payment.inbox.Inbox;
import io.github.nitbravoa92.shopstream.payment.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.payment.outbox.OutboxMessage;
import io.github.nitbravoa92.shopstream.payment.outbox.OutboxRepository;
import io.github.nitbravoa92.shopstream.payment.persistence.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    static final long CAPTURE_LIMIT_MINOR = 5000L;
    static final String LIMIT_EXCEEDED = "LIMIT_EXCEEDED";

    private final Inbox inbox;
    private final EventCodec eventCodec;
    private final OutboxRepository outboxRepository;
    private final PaymentRepository paymentRepository;

    public PaymentService(Inbox inbox,
                          EventCodec eventCodec,
                          OutboxRepository outboxRepository,
                          PaymentRepository paymentRepository) {
        this.inbox = inbox;
        this.eventCodec = eventCodec;
        this.outboxRepository = outboxRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public void handle(String eventId, String eventType, String payload) {
        if (!inbox.markProcessed(eventId)) {
            return;
        }
        if (CapturePaymentCommand.class.getSimpleName().equals(eventType)) {
            capture(eventCodec.read(payload, CapturePaymentCommand.class));
            return;
        }
        if (RefundPaymentCommand.class.getSimpleName().equals(eventType)) {
            refund(eventCodec.read(payload, RefundPaymentCommand.class));
            return;
        }
        throw new IllegalArgumentException(eventType);
    }

    private void capture(CapturePaymentCommand command) {
        String orderId = command.getOrderId();
        if (paymentRepository.existsById(orderId)) {
            return;
        }
        long amountMinor = command.amountMinor();
        if (amountMinor <= CAPTURE_LIMIT_MINOR) {
            paymentRepository.save(Payment.captured(orderId, amountMinor));
            reply(new PaymentCaptured(orderId));
            return;
        }
        paymentRepository.save(Payment.declined(orderId, amountMinor, LIMIT_EXCEEDED));
        reply(new PaymentDeclined(orderId, LIMIT_EXCEEDED));
    }

    private void refund(RefundPaymentCommand command) {
        String orderId = command.getOrderId();
        Payment payment = paymentRepository.findById(orderId).orElse(null);
        if (payment == null || !payment.isCaptured()) {
            return;
        }
        payment.markRefunded();
        reply(new PaymentRefunded(orderId));
    }

    private void reply(DomainEvent event) {
        outboxRepository.save(OutboxMessage.unpublished(
                UUID.randomUUID().toString(),
                event.getEventType(),
                eventCodec.write(event),
                event.getOrderId()));
    }
}
