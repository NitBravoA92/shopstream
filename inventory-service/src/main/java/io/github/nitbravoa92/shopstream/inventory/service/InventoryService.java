package io.github.nitbravoa92.shopstream.inventory.service;

import io.github.nitbravoa92.shopstream.events.DomainEvent;
import io.github.nitbravoa92.shopstream.events.ReleaseStockCommand;
import io.github.nitbravoa92.shopstream.events.ReserveStockCommand;
import io.github.nitbravoa92.shopstream.events.StockRejected;
import io.github.nitbravoa92.shopstream.events.StockReleased;
import io.github.nitbravoa92.shopstream.events.StockReserved;
import io.github.nitbravoa92.shopstream.inventory.domain.StockItem;
import io.github.nitbravoa92.shopstream.inventory.domain.StockReservation;
import io.github.nitbravoa92.shopstream.inventory.inbox.Inbox;
import io.github.nitbravoa92.shopstream.inventory.kafka.EventCodec;
import io.github.nitbravoa92.shopstream.inventory.outbox.OutboxMessage;
import io.github.nitbravoa92.shopstream.inventory.outbox.OutboxRepository;
import io.github.nitbravoa92.shopstream.inventory.persistence.StockItemRepository;
import io.github.nitbravoa92.shopstream.inventory.persistence.StockReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InventoryService {

    static final String INSUFFICIENT_STOCK = "INSUFFICIENT_STOCK";
    static final String UNKNOWN_SKU = "UNKNOWN_SKU";

    private final Inbox inbox;
    private final EventCodec eventCodec;
    private final OutboxRepository outboxRepository;
    private final StockItemRepository stockItemRepository;
    private final StockReservationRepository stockReservationRepository;

    public InventoryService(Inbox inbox,
                            EventCodec eventCodec,
                            OutboxRepository outboxRepository,
                            StockItemRepository stockItemRepository,
                            StockReservationRepository stockReservationRepository) {
        this.inbox = inbox;
        this.eventCodec = eventCodec;
        this.outboxRepository = outboxRepository;
        this.stockItemRepository = stockItemRepository;
        this.stockReservationRepository = stockReservationRepository;
    }

    @Transactional
    public void handle(String eventId, String eventType, String payload) {
        if (!inbox.markProcessed(eventId)) {
            return;
        }
        if (ReserveStockCommand.class.getSimpleName().equals(eventType)) {
            reserve(eventCodec.read(payload, ReserveStockCommand.class));
            return;
        }
        if (ReleaseStockCommand.class.getSimpleName().equals(eventType)) {
            release(eventCodec.read(payload, ReleaseStockCommand.class));
            return;
        }
        throw new IllegalArgumentException(eventType);
    }

    private void reserve(ReserveStockCommand command) {
        String orderId = command.getOrderId();
        if (stockReservationRepository.existsById(orderId)) {
            return;
        }
        StockItem item = stockItemRepository.findForUpdate(command.sku()).orElse(null);
        if (item == null) {
            reply(new StockRejected(orderId, UNKNOWN_SKU));
            return;
        }
        int quantity = command.quantity();
        if (!item.hasEnoughStock(quantity)) {
            reply(new StockRejected(orderId, INSUFFICIENT_STOCK));
            return;
        }
        item.decrement(quantity);
        stockReservationRepository.save(new StockReservation(orderId, command.sku(), quantity));
        reply(new StockReserved(orderId));
    }

    private void release(ReleaseStockCommand command) {
        String orderId = command.getOrderId();
        StockReservation reservation = stockReservationRepository.findById(orderId).orElse(null);
        if (reservation == null) {
            reply(new StockReleased(orderId));
            return;
        }
        if (reservation.isReleased()) {
            return;
        }
        StockItem item = stockItemRepository.findForUpdate(reservation.getSku()).orElseThrow();
        item.increment(reservation.getQuantity());
        reservation.release();
        reply(new StockReleased(orderId));
    }

    private void reply(DomainEvent event) {
        outboxRepository.save(OutboxMessage.unpublished(
                UUID.randomUUID().toString(),
                event.getEventType(),
                eventCodec.write(event),
                event.getOrderId()));
    }
}
