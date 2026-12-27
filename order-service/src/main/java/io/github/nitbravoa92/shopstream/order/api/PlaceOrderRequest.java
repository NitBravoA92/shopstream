package io.github.nitbravoa92.shopstream.order.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PlaceOrderRequest(
        @NotBlank String sku,
        @Positive int quantity,
        @Positive long unitPriceMinor) {
}
