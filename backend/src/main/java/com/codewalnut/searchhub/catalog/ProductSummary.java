package com.codewalnut.searchhub.catalog;

public class ProductSummary {
    private final String id;
    private final String name;
    private final ProductCategory category;
    private final int priceCents;

    public ProductSummary(Product product) {
        this.id = product.getId();
        this.name = product.getName();
        this.category = product.getCategory();
        this.priceCents = product.getPriceCents();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public int getPriceCents() {
        return priceCents;
    }
}
