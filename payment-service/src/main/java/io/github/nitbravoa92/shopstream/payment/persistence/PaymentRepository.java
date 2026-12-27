package io.github.nitbravoa92.shopstream.payment.persistence;

import io.github.nitbravoa92.shopstream.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, String> {
}
