package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.catalogue.CategoryRequest;
import com.lumi.assistant.dto.catalogue.CategoryResponse;
import com.lumi.assistant.dto.catalogue.FaqRequest;
import com.lumi.assistant.dto.catalogue.FaqResponse;
import com.lumi.assistant.dto.catalogue.ServiceRequest;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.dto.common.PublishRequest;
import com.lumi.assistant.service.catalogue.AdminCatalogueService;
import com.lumi.assistant.web.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin content management (A3): categories, services and FAQs.
 * Protected by SecurityConfig: /api/admin/** requires ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin/catalogue")
@Tag(name = "Admin — Catalogue", description = "Catalogue management (admin)")
public class AdminCatalogueController {

    private final AdminCatalogueService catalogueService;

    public AdminCatalogueController(AdminCatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    // ---------- Categories ----------

    @Operation(summary = "List all categories")
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listAllCategories()));
    }

    @Operation(summary = "Create a category")
    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CategoryRequest request, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Category created",
                catalogueService.createCategory(request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Update a category")
    @PutMapping("/categories/{categoryId}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated",
                catalogueService.updateCategory(categoryId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Delete a category")
    @DeleteMapping("/categories/{categoryId}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @PathVariable Long categoryId, HttpServletRequest http) {
        catalogueService.deleteCategory(categoryId, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Category deleted", null));
    }

    // ---------- Services ----------

    @Operation(summary = "List all services")
    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceResponse>>> services() {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listAllServices()));
    }

    @Operation(summary = "Create a service")
    @PostMapping("/services")
    public ResponseEntity<ApiResponse<ServiceResponse>> createService(
            @Valid @RequestBody ServiceRequest request, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Service created",
                catalogueService.createService(request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Update a service")
    @PutMapping("/services/{serviceId}")
    public ResponseEntity<ApiResponse<ServiceResponse>> updateService(
            @PathVariable Long serviceId,
            @Valid @RequestBody ServiceRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Service updated",
                catalogueService.updateService(serviceId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Publish or unpublish a service")
    @PatchMapping("/services/{serviceId}/publish")
    public ResponseEntity<ApiResponse<ServiceResponse>> publishService(
            @PathVariable Long serviceId,
            @Valid @RequestBody PublishRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Service updated",
                catalogueService.setServicePublished(
                        serviceId, request.getPublished(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Delete a service")
    @DeleteMapping("/services/{serviceId}")
    public ResponseEntity<ApiResponse<Void>> deleteService(
            @PathVariable Long serviceId, HttpServletRequest http) {
        catalogueService.deleteService(serviceId, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Service deleted", null));
    }

    // ---------- FAQs ----------

    @Operation(summary = "List FAQs (optionally for one service)")
    @GetMapping("/faqs")
    public ResponseEntity<ApiResponse<List<FaqResponse>>> faqs(
            @RequestParam(required = false) Long serviceId) {
        return ResponseEntity.ok(ApiResponse.ok(catalogueService.listFaqs(serviceId)));
    }

    @Operation(summary = "Create an FAQ")
    @PostMapping("/faqs")
    public ResponseEntity<ApiResponse<FaqResponse>> createFaq(
            @Valid @RequestBody FaqRequest request, HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("FAQ created",
                catalogueService.createFaq(request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Update an FAQ")
    @PutMapping("/faqs/{faqId}")
    public ResponseEntity<ApiResponse<FaqResponse>> updateFaq(
            @PathVariable Long faqId,
            @Valid @RequestBody FaqRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("FAQ updated",
                catalogueService.updateFaq(faqId, request, CurrentUser.actor(http))));
    }

    @Operation(summary = "Publish or unpublish an FAQ")
    @PatchMapping("/faqs/{faqId}/publish")
    public ResponseEntity<ApiResponse<FaqResponse>> publishFaq(
            @PathVariable Long faqId,
            @Valid @RequestBody PublishRequest request, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("FAQ updated",
                catalogueService.setFaqPublished(
                        faqId, request.getPublished(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Delete an FAQ")
    @DeleteMapping("/faqs/{faqId}")
    public ResponseEntity<ApiResponse<Void>> deleteFaq(
            @PathVariable Long faqId, HttpServletRequest http) {
        catalogueService.deleteFaq(faqId, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("FAQ deleted", null));
    }
}
