package io.github.nitbravoa92.shopstream.payment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @Column(name = "order_id", nullable = false, length = 36)
    private String orderId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status;

    @Column(length = 64)
    private String reason;

    protected Payment() {
    }

    public static Payment captured(String orderId, long amountMinor) {
        Payment payment = new Payment();
        payment.orderId = orderId;
        payment.amountMinor = amountMinor;
        payment.status = PaymentStatus.CAPTURED;
        return payment;
    }

    public static Payment declined(String orderId, long amountMinor, String reason) {
        Payment payment = new Payment();
        payment.orderId = orderId;
        payment.amountMinor = amountMinor;
        payment.status = PaymentStatus.DECLINED;
        payment.reason = reason;
        return payment;
    }

    public void markRefunded() {
        this.status = PaymentStatus.REFUNDED;
    }

    public boolean isCaptured() {
        return status == PaymentStatus.CAPTURED;
    }

    public boolean isDeclined() {
        return status == PaymentStatus.DECLINED;
    }

    public boolean isRefunded() {
        return status == PaymentStatus.REFUNDED;
    }

    public String getOrderId() {
        return orderId;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }
}
