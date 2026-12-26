package com.codewalnut.searchhub.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SearchService {
    private final MongoTemplate mongoTemplate;

    public SearchService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public SearchResponse search(String rawQuery, String rawCategory, int page, int size) {
        String queryText = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        if (queryText.codePointCount(0, queryText.length()) > 80) {
            throw new IllegalArgumentException("q must be at most 80 characters");
        }
        if (page < 0 || page > 1000) {
            throw new IllegalArgumentException("page must be between 0 and 1000");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size must be between 1 and 100");
        }

        ProductCategory category = parseCategory(rawCategory);
        Query matching = matchingQuery(queryText, category);
        long total = mongoTemplate.count(matching, Product.class);

        Query paged = matchingQuery(queryText, category)
                .with(Sort.by(Sort.Order.asc("nameKey"), Sort.Order.asc("_id")))
                .skip((long) page * size)
                .limit(size);

        List<ProductSummary> items = new ArrayList<ProductSummary>();
        for (Product product : mongoTemplate.find(paged, Product.class)) {
            items.add(new ProductSummary(product));
        }
        return new SearchResponse(items, page, size, total);
    }

    private ProductCategory parseCategory(String rawCategory) {
        String value = rawCategory == null ? "" : rawCategory.trim();
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return ProductCategory.valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("category must be TOOLS, OFFICE, or ELECTRONICS");
        }
    }

    private Query matchingQuery(String queryText, ProductCategory category) {
        List<Criteria> criteria = new ArrayList<Criteria>();
        criteria.add(Criteria.where("active").is(true));
        if (!queryText.isEmpty()) {
            String upperBound = prefixUpperBound(queryText);
            Criteria prefix = Criteria.where("nameKey").gte(queryText);
            if (upperBound != null) {
                prefix.lt(upperBound);
            }
            criteria.add(prefix);
        }
        if (category != null) {
            criteria.add(Criteria.where("category").is(category));
        }
        return new Query(new Criteria().andOperator(criteria.toArray(new Criteria[criteria.size()])));
    }

    static String prefixUpperBound(String prefix) {
        int[] codePoints = prefix.codePoints().toArray();
        for (int index = codePoints.length - 1; index >= 0; index--) {
            if (codePoints[index] < Character.MAX_CODE_POINT) {
                int next = codePoints[index] + 1;
                if (next >= Character.MIN_SURROGATE && next <= Character.MAX_SURROGATE) {
                    next = Character.MAX_SURROGATE + 1;
                }
                StringBuilder upper = new StringBuilder();
                for (int previous = 0; previous < index; previous++) {
                    upper.appendCodePoint(codePoints[previous]);
                }
                upper.appendCodePoint(next);
                return upper.toString();
            }
        }
        return null;
    }
}
