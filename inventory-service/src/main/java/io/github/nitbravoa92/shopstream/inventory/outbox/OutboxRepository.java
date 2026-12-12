package io.github.nitbravoa92.shopstream.inventory.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OutboxRepository extends JpaRepository<OutboxMessage, String> {

    @Query("select message.id from OutboxMessage message where message.publishedAt is null order by message.id")
    List<String> findUnpublishedIds();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select message from OutboxMessage message where message.id = :id")
    Optional<OutboxMessage> lockById(@Param("id") String id);

    boolean existsByOrderIdAndEventType(String orderId, String eventType);
}
