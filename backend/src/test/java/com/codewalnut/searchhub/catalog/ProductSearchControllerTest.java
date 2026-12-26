package com.codewalnut.searchhub.catalog;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductSearchController.class)
@Import(ApiExceptionHandler.class)
class ProductSearchControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SearchService searchService;

    @Test
    void returnsTheSearchResponseContract() throws Exception {
        when(searchService.search("alpha", "TOOLS", 0, 2))
                .thenReturn(new SearchResponse(Collections.singletonList(new ProductSummary(
                        new Product("FIX-001", "Alpha Drill", "alpha drill",
                                ProductCategory.TOOLS, 10000, true))), 0, 2, 3));

        mockMvc.perform(get("/api/products/search")
                        .param("q", "alpha")
                        .param("category", "TOOLS")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[0].priceCents").value(10000))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void rejectsNonnumericPaginationAsBadRequest() throws Exception {
        mockMvc.perform(get("/api/products/search").param("size", "many"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid search parameter"));
    }
}
