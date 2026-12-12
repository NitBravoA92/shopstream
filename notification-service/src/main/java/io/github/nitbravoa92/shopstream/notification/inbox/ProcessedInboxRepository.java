package io.github.nitbravoa92.shopstream.notification.inbox;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedInboxRepository extends JpaRepository<ProcessedInbox, String> {
}
