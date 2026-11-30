package com.fonseca.algashop.product.catalog.presentation;

import com.fonseca.algashop.product.catalog.application.product.management.ProductInput;
import com.fonseca.algashop.product.catalog.application.product.management.ProductManagementApplicationService;
import com.fonseca.algashop.product.catalog.application.product.query.*;
import com.fonseca.algashop.product.catalog.application.utility.Mapper;
import com.fonseca.algashop.product.catalog.application.utility.PageModel;
import com.fonseca.algashop.product.catalog.domain.model.category.CategoryNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductControllerIT extends AbstractPresentationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private Mapper mapper;

    @MockitoBean
    private ProductQueryService productQueryService;

    @MockitoBean
    private ProductManagementApplicationService productManagementApplicationService;

    @Test
    void shouldCreateProductWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        ProductDetailOutput output = ProductDetailOutputTestDataBuilder.aProduct()
            .build();

        ProductInput input = toInput(output);

        Mockito.when(productManagementApplicationService.create(any(ProductInput.class)))
            .thenReturn(output);

        mockMvc.perform(post("/api/v1/products")
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value(output.getName()));
    }

    @Test
    void shouldReturnUnprocessableEntityWhenCreatingProductWithNonExistentCategory() throws Exception {
        UUID operatorId = UUID.randomUUID();
        ProductDetailOutput output = ProductDetailOutputTestDataBuilder
            .aProduct()
            .build();
        ProductInput input = toInput(output);

        Mockito.when(productManagementApplicationService.create(any(ProductInput.class)))
            .thenThrow(new CategoryNotFoundException(input.getCategoryId()));

        mockMvc.perform(post("/api/v1/products")
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToCreateProduct() throws Exception {
        UUID customerId = UUID.randomUUID();
        ProductDetailOutput output = ProductDetailOutputTestDataBuilder.aProduct()
            .build();
        ProductInput input = toInput(output);

        mockMvc.perform(post("/api/v1/products")
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_PRODUCTS_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithInvalidData() throws Exception {
        UUID operatorId = UUID.randomUUID();
        ProductInput invalidInput = ProductInput.builder().build();

        mockMvc.perform(post("/api/v1/products")
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidInput)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldUpdateProductWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        ProductDetailOutput output = ProductDetailOutputTestDataBuilder.aProductAlt1().build();

        ProductInput input = toInput(output);

        Mockito.when(productManagementApplicationService.update(eq(output.getId()), any(ProductInput.class)))
            .thenReturn(output);

        mockMvc.perform(put("/api/v1/products/{productId}", output.getId())
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value("Desktop I9000"));
    }

    @Test
    void shouldEnableProductWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(put("/api/v1/products/{productId}/enable", productId)
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE)))
            .andExpect(status().isNoContent());

        Mockito.verify(productManagementApplicationService).enable(productId);
    }

    @Test
    void shouldDisableProductWhenNonCustomerWithWriteScope() throws Exception {
        UUID operatorId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/products/{productId}/enable", productId)
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_WRITE)))
            .andExpect(status().isNoContent());

        Mockito.verify(productManagementApplicationService).disable(productId);
    }

    @Test
    void shouldReturnForbiddenWhenCustomerTriesToDisableProduct() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/products/{productId}/enable", productId)
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_PRODUCTS_WRITE)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldFindProductByIdWithCacheAndETagHeaders() throws Exception {
        UUID customerId = UUID.randomUUID();
        ProductDetailOutput output = ProductDetailOutputTestDataBuilder.aProduct()
            .version(2L)
            .build();

        Mockito.when(productQueryService.findById(output.getId())).thenReturn(output);

        mockMvc.perform(get("/api/v1/products/{productId}", output.getId())
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_PRODUCTS_READ)))
            .andExpect(status().isOk())
            .andExpect(header().exists("Cache-Control"))
            .andExpect(header().string("ETag", "\"product:id:" + output.getId() + ":v:2\""))
            .andExpect(header().exists("Last-Modified"))
            .andExpect(jsonPath("$.id").value(output.getId().toString()))
            .andExpect(jsonPath("$.name").value(output.getName()));
    }

    @Test
    void shouldFilterProductsWhenAuthenticatedWithReadScope() throws Exception {
        UUID customerId = UUID.randomUUID();

        PageModel<ProductSummaryOutput> page = PageModel.<ProductSummaryOutput>builder()
            .number(0)
            .size(10)
            .totalElements(1)
            .totalPages(1)
            .content(List.of(
                ProductSummaryOutput.builder()
                    .id(UUID.randomUUID())
                    .name("Notebook X11")
                    .build()
            ))
            .build();

        Mockito.when(productQueryService.filter(any(ProductFilter.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/products")
                .with(authenticatedAs(customerId, ROLE_CUSTOMER, SCOPE_PRODUCTS_READ)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].name").value("Notebook X11"));
    }

    @Test
    void shouldRestockProductWhenManagerWithStockScope() throws Exception {
        UUID managerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        String json = """
            {
              "quantity": 10
            }
            """;

        mockMvc.perform(post("/api/v1/products/{productId}/restock", productId)
                .with(authenticatedAs(managerId, ROLE_MANAGER, SCOPE_PRODUCTS_STOCK_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNoContent());

        Mockito.verify(productManagementApplicationService).restock(productId, 10);
    }

    @Test
    void shouldWithdrawProductWhenManagerWithStockScope() throws Exception {
        UUID managerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        String json = """
            {
              "quantity": 5
            }
            """;
        mockMvc.perform(post("/api/v1/products/{productId}/withdraw", productId)
                .with(authenticatedAs(managerId, ROLE_MANAGER, SCOPE_PRODUCTS_STOCK_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isNoContent());
        Mockito.verify(productManagementApplicationService).withdraw(productId, 5);
    }

    @Test
    void shouldReturnForbiddenWhenOperatorTriesToRestockProduct() throws Exception {
        UUID operatorId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        String json = """
            {
            "quantity": 10
            }
            """;
        mockMvc.perform(post("/api/v1/products/{productId}/restock", productId)
                .with(authenticatedAs(operatorId, ROLE_OPERATOR, SCOPE_PRODUCTS_STOCK_WRITE))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnUnauthorizedWhenUserIsNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
            .andExpect(status().isUnauthorized());
    }

    private ProductInput toInput(ProductDetailOutput output) {
        ProductInput input = mapper.convert(output, ProductInput.class);
        input.setCategoryId(output.getCategory().getId());
        return input;
    }
}