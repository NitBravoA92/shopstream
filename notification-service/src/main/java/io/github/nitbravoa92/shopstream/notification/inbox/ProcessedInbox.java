package io.github.nitbravoa92.shopstream.notification.inbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "processed_inbox")
public class ProcessedInbox {

    @Id
    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    protected ProcessedInbox() {
    }

    public ProcessedInbox(String eventId) {
        this.eventId = eventId;
    }

    public String getEventId() {
        return eventId;
    }
}
