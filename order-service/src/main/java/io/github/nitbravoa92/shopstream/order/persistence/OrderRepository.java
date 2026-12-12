package io.github.nitbravoa92.shopstream.order.persistence;

import io.github.nitbravoa92.shopstream.order.domain.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, String> {
}
