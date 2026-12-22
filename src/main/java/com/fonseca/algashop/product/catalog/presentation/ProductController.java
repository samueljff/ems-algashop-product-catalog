package com.fonseca.algashop.product.catalog.presentation;

import com.fonseca.algashop.product.catalog.application.product.management.ProductInput;
import com.fonseca.algashop.product.catalog.application.product.management.ProductManagementApplicationService;
import com.fonseca.algashop.product.catalog.application.product.query.ProductDetailOutput;
import com.fonseca.algashop.product.catalog.application.product.query.ProductFilter;
import com.fonseca.algashop.product.catalog.application.product.query.ProductQueryService;
import com.fonseca.algashop.product.catalog.application.product.query.ProductSummaryOutput;
import com.fonseca.algashop.product.catalog.application.utility.PageModel;
import com.fonseca.algashop.product.catalog.domain.model.category.CategoryNotFoundException;
import com.fonseca.algashop.product.catalog.infrastructure.security.SecurityAnnotations.CanReadProducts;
import com.fonseca.algashop.product.catalog.infrastructure.security.SecurityAnnotations.CanWriteProducts;
import com.fonseca.algashop.product.catalog.infrastructure.security.SecurityAnnotations.CanWriteProductsStock;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductQueryService productQueryService;
    private final ProductManagementApplicationService productManagementApplicationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @CanWriteProducts
    public ProductDetailOutput create(@RequestBody @Valid ProductInput input) {
        UUID productId;
        try {
            return productManagementApplicationService.create(input);
        } catch (CategoryNotFoundException e) {
            throw new UnprocessableContentException(e.getMessage(), e);
        }
    }

    @PutMapping("/{productId}")
    @CanWriteProducts
    public ProductDetailOutput update(@PathVariable UUID productId, @RequestBody @Valid ProductInput input) {
        return productManagementApplicationService.update(productId, input);
    }

    @PutMapping("/{productId}/enable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @CanWriteProducts
    public void enable(@PathVariable UUID productId) {
        productManagementApplicationService.enable(productId);
    }

    @DeleteMapping("/{productId}/enable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @CanWriteProducts
    public void disable(@PathVariable UUID productId) {
        productManagementApplicationService.disable(productId);
    }

    @GetMapping("/{productId}")
    @CanReadProducts
    @SneakyThrows
    public ResponseEntity<ProductDetailOutput> findBYId(@PathVariable UUID productId) {
        log.info("Get product {}", productId);
            Thread.sleep(Duration.ofMillis(100));
        ProductDetailOutput product = productQueryService.findById(productId);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic())
            .eTag("product:id:" + product.getId() + ":v:" + product.getVersion())
            .lastModified(product.getUpdatedAt().toInstant())
            .body(product);
    }

    @SneakyThrows
    @GetMapping
    @CanReadProducts
    public ResponseEntity<PageModel<ProductSummaryOutput>> filter(ProductFilter productFilter) {
        log.info("Get product filter!");
        Thread.sleep(Duration.ofMillis(100));
        return ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofMinutes(1)).cachePublic())
            .body(productQueryService.filter(productFilter));
    }

    @PostMapping("/{productId}/restock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @CanWriteProductsStock
    public void restock(@PathVariable UUID productId, @RequestBody @Valid ProductQuantityModel productQuantityModel) {
        productManagementApplicationService.restock(productId, productQuantityModel.getQuantity());
    }

    @PostMapping("/{productId}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @CanWriteProductsStock
    public void withdraw(@PathVariable UUID productId, @RequestBody @Valid ProductQuantityModel productQuantityModel) {
        productManagementApplicationService.withdraw(productId, productQuantityModel.getQuantity());
    }
}
