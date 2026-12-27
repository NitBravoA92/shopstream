package io.github.nitbravoa92.shopstream.order.api;

import io.github.nitbravoa92.shopstream.order.domain.OfferedItem;
import io.github.nitbravoa92.shopstream.order.domain.OrderStatus;
import io.github.nitbravoa92.shopstream.order.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/desk")
public class OrderDeskController {

    private final OrderService orderService;

    public OrderDeskController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/catalog")
    public List<CatalogItem> catalog() {
        return Arrays.stream(OfferedItem.values())
                .map(item -> new CatalogItem(item.name(), item.label()))
                .toList();
    }

    @GetMapping("/stages")
    public List<CodedLabel> stages() {
        return List.of(OrderStatus.PENDING, OrderStatus.STOCK_RESERVED, OrderStatus.CONFIRMED).stream()
                .map(CodedLabel::from)
                .toList();
    }

    @GetMapping("/orders")
    public List<OrderResponse> orders() {
        return orderService.list().stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/dashboard")
    public OrderSummary dashboard() {
        return orderService.summarize();
    }

    public record CatalogItem(String sku, String label) {
    }
}
