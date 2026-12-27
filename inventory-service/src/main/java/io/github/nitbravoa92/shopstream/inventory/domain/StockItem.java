package io.github.nitbravoa92.shopstream.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock_item")
public class StockItem {

    @Id
    @Column(nullable = false, length = 64)
    private String sku;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;

    protected StockItem() {
    }

    public boolean hasEnoughStock(int quantity) {
        return quantityOnHand >= quantity;
    }

    public void decrement(int quantity) {
        this.quantityOnHand -= quantity;
    }

    public void increment(int quantity) {
        this.quantityOnHand += quantity;
    }

    public String getSku() {
        return sku;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }
}
