package io.github.nitbravoa92.shopstream.notification.persistence;

import io.github.nitbravoa92.shopstream.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, String> {
}
