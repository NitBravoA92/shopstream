package io.github.nitbravoa92.shopstream.order.api;

import java.util.List;

public record OrderSummary(List<CountBucket> ordersByStatus, long orderCount) {
}
