package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.catalogue.CategoryResponse;
import com.lumi.assistant.dto.catalogue.FaqResponse;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.service.catalogue.ServiceCatalogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * User-facing service catalogue (U3).
 *
 * <p>Read-only. Only active categories/services and published FAQs are
 * returned. All data comes from {@link ServiceCatalogueService} — nothing is
 * fabricated.</p>
 */
@RestController
@RequestMapping("/api/catalogue")
@Tag(name = "Catalogue", description = "Service catalogue (user)")
public class CatalogueController {

    private final ServiceCatalogueService catalogueService;

    public CatalogueController(ServiceCatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @Operation(summary = "List active service categories")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listActiveCategories()));
    }

    @Operation(summary = "Search active services (paginated)")
    @GetMapping("/services")
    public ResponseEntity<ApiResponse<PageResponse<ServiceResponse>>> services(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                catalogueService.searchServices(q, categoryId, page, size)));
    }

    @Operation(summary = "List featured active services")
    @GetMapping("/services/featured")
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> featured() {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listFeatured()));
    }

    @Operation(summary = "List active services in a category")
    @GetMapping("/services/category/{categoryId}")
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> byCategory(
            @PathVariable Long categoryId) {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listByCategory(categoryId)));
    }

    @Operation(summary = "Get an active service by slug (increments view count)")
    @GetMapping("/services/{slug}")
    public ResponseEntity<ApiResponse<ServiceResponse>> bySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.getActiveServiceBySlug(slug)));
    }

    @Operation(summary = "List published FAQs for a service")
    @GetMapping("/services/{serviceId}/faqs")
    public ResponseEntity<ApiResponse<List<FaqResponse>>> serviceFaqs(
            @PathVariable Long serviceId) {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listPublishedFaqs(serviceId)));
    }

    @Operation(summary = "List all published FAQs")
    @GetMapping("/faqs")
    public ResponseEntity<ApiResponse<List<FaqResponse>>> faqs() {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listPublishedFaqs(null)));
    }
}
