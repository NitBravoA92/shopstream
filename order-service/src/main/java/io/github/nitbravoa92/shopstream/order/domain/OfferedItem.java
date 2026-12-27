package io.github.nitbravoa92.shopstream.order.domain;

public enum OfferedItem {
    MUG("Ceramic mug"),
    RARE("Limited mug");

    private final String label;

    OfferedItem(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
