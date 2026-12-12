package io.github.nitbravoa92.shopstream.inventory.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "outbox")
public class OutboxMessage {

    @Id
    @Column(nullable = false, length = 36)
    private String id;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String payload;

    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected OutboxMessage() {
    }

    public static OutboxMessage unpublished(String id, String eventType, String payload, String orderId) {
        OutboxMessage message = new OutboxMessage();
        message.id = id;
        message.eventType = eventType;
        message.payload = payload;
        message.orderId = orderId;
        return message;
    }

    public void markPublished(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public boolean isPublished() {
        return publishedAt != null;
    }

    public String getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public String getOrderId() {
        return orderId;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
