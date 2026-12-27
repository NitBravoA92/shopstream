package io.github.nitbravoa92.shopstream.notification.service;

import io.github.nitbravoa92.shopstream.events.OrderConfirmed;
import io.github.nitbravoa92.shopstream.notification.domain.Notification;
import io.github.nitbravoa92.shopstream.notification.inbox.Inbox;
import io.github.nitbravoa92.shopstream.notification.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.notification.persistence.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final Inbox inbox;
    private final EventCodec eventCodec;
    private final NotificationRepository notificationRepository;

    public NotificationService(Inbox inbox, EventCodec eventCodec, NotificationRepository notificationRepository) {
        this.inbox = inbox;
        this.eventCodec = eventCodec;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void handle(String eventId, String eventType, String payload) {
        if (!inbox.markProcessed(eventId)) {
            return;
        }
        if (!OrderConfirmed.class.getSimpleName().equals(eventType)) {
            throw new IllegalArgumentException(eventType);
        }
        OrderConfirmed event = eventCodec.read(payload, OrderConfirmed.class);
        String orderId = event.getOrderId();
        if (notificationRepository.existsById(orderId)) {
            return;
        }
        notificationRepository.save(Notification.confirmed(orderId, event.amountMinor()));
    }
}
