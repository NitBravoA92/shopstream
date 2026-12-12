package io.github.nitbravoa92.shopstream.notification.inbox;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class Inbox {

    private final ProcessedInboxRepository processedInboxRepository;

    public Inbox(ProcessedInboxRepository processedInboxRepository) {
        this.processedInboxRepository = processedInboxRepository;
    }

    public boolean markProcessed(String eventId) {
        if (processedInboxRepository.existsById(eventId)) {
            return false;
        }
        try {
            processedInboxRepository.saveAndFlush(new ProcessedInbox(eventId));
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }
}
