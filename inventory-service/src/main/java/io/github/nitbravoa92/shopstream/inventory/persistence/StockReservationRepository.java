package io.github.nitbravoa92.shopstream.inventory.persistence;

import io.github.nitbravoa92.shopstream.inventory.domain.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockReservationRepository extends JpaRepository<StockReservation, String> {
}
