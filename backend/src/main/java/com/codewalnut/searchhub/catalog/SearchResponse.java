package com.codewalnut.searchhub.catalog;

import java.util.List;

public class SearchResponse {
    private final List<ProductSummary> items;
    private final int page;
    private final int size;
    private final long total;
    private final long totalPages;

    public SearchResponse(List<ProductSummary> items, int page, int size, long total) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.total = total;
        this.totalPages = total == 0 ? 0 : (total + size - 1) / size;
    }

    public List<ProductSummary> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }

    public long getTotalPages() {
        return totalPages;
    }
}
