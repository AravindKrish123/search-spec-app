package com.codewalnut.searchhub.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

class SearchServiceTest {
    private MongoTemplate mongoTemplate;
    private SearchService service;

    @BeforeEach
    void setUp() {
        mongoTemplate = org.mockito.Mockito.mock(MongoTemplate.class);
        service = new SearchService(mongoTemplate);
        when(mongoTemplate.find(any(Query.class), eq(Product.class))).thenReturn(Collections.<Product>emptyList());
        when(mongoTemplate.count(any(Query.class), eq(Product.class))).thenReturn(3L);
    }

    @Test
    void buildsLiteralPrefixRangeAndBoundedMongoPage() {
        SearchResponse response = service.search(" A+B ", "ELECTRONICS", 1, 2);

        assertEquals(1, response.getPage());
        assertEquals(2, response.getSize());
        assertEquals(3L, response.getTotal());
        assertEquals(2L, response.getTotalPages());

        org.mockito.ArgumentCaptor<Query> queryCaptor = org.mockito.ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(queryCaptor.capture(), eq(Product.class));
        Query query = queryCaptor.getValue();
        assertEquals(2, query.getSkip());
        assertEquals(2, query.getLimit());
        List<?> clauses = (List<?>) query.getQueryObject().get("$and");
        Document active = (Document) clauses.get(0);
        Document prefixClause = (Document) clauses.get(1);
        Document categoryClause = (Document) clauses.get(2);
        assertEquals(Boolean.TRUE, active.get("active"));
        Document prefix = (Document) prefixClause.get("nameKey");
        assertEquals("a+b", prefix.get("$gte"));
        assertEquals("a+c", prefix.get("$lt"));
        assertEquals(ProductCategory.ELECTRONICS, categoryClause.get("category"));
        assertFalse(query.getQueryObject().toString().contains("$regex"));
        assertEquals(1, query.getSortObject().get("nameKey"));
        assertEquals(1, query.getSortObject().get("_id"));
    }

    @Test
    void rejectsInvalidSearchBoundsBeforeQueryingMongo() {
        assertThrows(IllegalArgumentException.class, () -> service.search("", "", 1001, 20));
        assertThrows(IllegalArgumentException.class, () -> service.search("", "", 0, 101));
        assertThrows(IllegalArgumentException.class,
                () -> service.search(new String(new char[81]).replace('\0', 'x'), "", 0, 20));
        assertThrows(IllegalArgumentException.class, () -> service.search("", "TO", 0, 20));
    }
}
