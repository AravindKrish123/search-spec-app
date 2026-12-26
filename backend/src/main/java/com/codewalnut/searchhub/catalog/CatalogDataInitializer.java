package com.codewalnut.searchhub.catalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class CatalogDataInitializer implements ApplicationRunner {
    private static final int GENERATED_COUNT = 50000;
    private static final int EXPECTED_COUNT = GENERATED_COUNT + 7;
    private static final int BATCH_SIZE = 500;

    private final MongoTemplate mongoTemplate;
    private final boolean seedEnabled;

    public CatalogDataInitializer(MongoTemplate mongoTemplate,
                                  @Value("${catalog.seed:true}") boolean seedEnabled) {
        this.mongoTemplate = mongoTemplate;
        this.seedEnabled = seedEnabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureIndexes();
        if (!seedEnabled) {
            return;
        }

        long currentCount = mongoTemplate.count(new org.springframework.data.mongodb.core.query.Query(), Product.class);
        if (currentCount == EXPECTED_COUNT) {
            return;
        }
        if (currentCount != 0) {
            throw new IllegalStateException("Expected an empty catalog or exactly " + EXPECTED_COUNT
                    + " seeded products, found " + currentCount + ". Reset the local MongoDB volume to reseed.");
        }
        seed();
    }

    private void ensureIndexes() {
        mongoTemplate.indexOps(Product.class).ensureIndex(
                new Index().on("active", Sort.Direction.ASC).on("nameKey", Sort.Direction.ASC)
                        .on("_id", Sort.Direction.ASC).named("active_name_id"));
        mongoTemplate.indexOps(Product.class).ensureIndex(
                new Index().on("active", Sort.Direction.ASC).on("category", Sort.Direction.ASC)
                        .on("nameKey", Sort.Direction.ASC).on("_id", Sort.Direction.ASC)
                        .named("active_category_name_id"));
    }

    private void seed() {
        List<Product> batch = new ArrayList<Product>(BATCH_SIZE);
        for (int index = 0; index < GENERATED_COUNT; index++) {
            String name = String.format(Locale.ROOT, "Item %05d", index);
            ProductCategory category = ProductCategory.values()[index % ProductCategory.values().length];
            batch.add(new Product(String.format(Locale.ROOT, "ITEM-%05d", index), name,
                    name.toLowerCase(Locale.ROOT), category, 250 + (index * 37 % 50000), index % 7 != 0));
            if (batch.size() == BATCH_SIZE) {
                mongoTemplate.insert(batch, Product.class);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mongoTemplate.insert(batch, Product.class);
        }
        mongoTemplate.insert(fixtures(), Product.class);
    }

    private List<Product> fixtures() {
        return Arrays.asList(
                new Product("FIX-001", "Alpha Drill", "alpha drill", ProductCategory.TOOLS, 10000, true),
                new Product("FIX-002", "Alpha Drill", "alpha drill", ProductCategory.TOOLS, 12000, true),
                new Product("FIX-003", "Alpha Driver", "alpha driver", ProductCategory.TOOLS, 9000, true),
                new Product("FIX-004", "Alpha Hidden", "alpha hidden", ProductCategory.TOOLS, 8000, false),
                new Product("FIX-005", "A+B Adapter", "a+b adapter", ProductCategory.ELECTRONICS, 5000, true),
                new Product("FIX-006", "AB Adapter", "ab adapter", ProductCategory.ELECTRONICS, 6000, true),
                new Product("FIX-007", "Alpha Notebook", "alpha notebook", ProductCategory.OFFICE, 3000, true));
    }
}
