package com.fonseca.algashop.product.catalog.presentation;

import com.fonseca.algashop.product.catalog.application.category.managment.CategoryInput;
import com.fonseca.algashop.product.catalog.application.category.managment.CategoryManagementApplicationService;
import com.fonseca.algashop.product.catalog.application.category.query.CategoryDetailOutput;
import com.fonseca.algashop.product.catalog.application.category.query.CategoryFilter;
import com.fonseca.algashop.product.catalog.application.category.query.CategoryOutputTestDataBuilder;
import com.fonseca.algashop.product.catalog.application.category.query.CategoryQueryService;
import com.fonseca.algashop.product.catalog.application.utility.PageModel;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CategoryControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @MockitoBean
    private CategoryManagementApplicationService categoryManagementService;

    @Test
    void shouldCreateCategoryWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        CategoryDetailOutput output = CategoryOutputTestDataBuilder.aCategory().build();

        CategoryInput input = CategoryInput.builder()
            .name(output.getName())
            .enabled(output.getEnabled())
            .build();

        Mockito.when(categoryManagementService.create(any(CategoryInput.class))).thenReturn(output.getId());
        Mockito.when(categoryQueryService.findById(output.getId())).thenReturn(output);

        mockMvc.perform(post("/api/v1/categories")
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_CATEGORIES_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value(output.getName()));
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToCreateCategory() throws Exception {
        UUID customerId = UUID.randomUUID();

        CategoryInput input = CategoryInput.builder()
            .name("Electronics")
            .enabled(true)
            .build();

        mockMvc.perform(post("/api/v1/categories")
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_CATEGORIES_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnBadRequestWhenCreatingCategoryWithInvalidData() throws Exception {
        UUID operatorId = UUID.randomUUID();
        CategoryInput invalidInput = CategoryInput.builder().build();

        mockMvc.perform(post("/api/v1/categories")
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_CATEGORIES_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidInput)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldUpdateCategoryWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        CategoryDetailOutput output = CategoryOutputTestDataBuilder.aCategoryAlt().build();

        CategoryInput input = CategoryInput.builder()
            .name(output.getName())
            .enabled(output.getEnabled())
            .build();

        Mockito.when(categoryQueryService.findById(output.getId())).thenReturn(output);

        mockMvc.perform(put("/api/v1/categories/{categoryId}", output.getId())
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_CATEGORIES_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value(output.getName()));

        Mockito.verify(categoryManagementService).update(eq(output.getId()), any(CategoryInput.class));
    }

    @Test
    void shouldDisableCategoryWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", categoryId)
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_CATEGORIES_WRITE)))
            .andExpect(status().isNoContent());

        Mockito.verify(categoryManagementService).disable(categoryId);
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToDisableCategory() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/categories/{categoryId}", categoryId)
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_CATEGORIES_WRITE)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldFindCategoryByIdWithCacheAndETagHeaders() throws Exception {
        UUID customerId = UUID.randomUUID();
        CategoryDetailOutput output = CategoryOutputTestDataBuilder.aCategory()
            .version(1L)
            .updatedAt(OffsetDateTime.now())
            .build();

        Mockito.when(categoryQueryService.findById(output.getId())).thenReturn(output);

        mockMvc.perform(get("/api/v1/categories/{categoryId}", output.getId())
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_CATEGORIES_READ)))
            .andExpect(status().isOk())
            .andExpect(header().exists("Cache-Control"))
            .andExpect(header().string("ETag", "\"categoryId:" + output.getId() + ":v:1\""))
            .andExpect(header().exists("Last-Modified"))
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value(output.getName()));
    }

    @Test
    void shouldFilterCategoriesWhenAuthenticatedWithReadScope() throws Exception {
        UUID customerId = UUID.randomUUID();
        OffsetDateTime lastModified = OffsetDateTime.now();

        CategoryDetailOutput category1 = CategoryOutputTestDataBuilder.aCategory().build();
        CategoryDetailOutput category2 = CategoryOutputTestDataBuilder.aCategoryAlt().build();

        PageModel<CategoryDetailOutput> page = PageModel.<CategoryDetailOutput>builder()
            .number(0)
            .size(10)
            .totalElements(2)
            .totalPages(1)
            .content(List.of(category1, category2))
            .build();

        Mockito.when(categoryQueryService.lasModified()).thenReturn(lastModified);
        Mockito.when(categoryQueryService.filter(any(CategoryFilter.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/categories")
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_CATEGORIES_READ)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].name").value(category1.getName()))
            .andExpect(jsonPath("$.content[1].name").value(category2.getName()));
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
            .andExpect(status().isUnauthorized());
    }
}
