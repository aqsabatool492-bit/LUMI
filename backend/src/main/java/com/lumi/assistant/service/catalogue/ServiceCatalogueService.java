package com.lumi.assistant.service.catalogue;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.catalogue.CategoryResponse;
import com.lumi.assistant.dto.catalogue.FaqResponse;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.entity.Faq;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.repository.FaqRepository;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * User-facing service catalogue (U3): categories, services, search and FAQs.
 * Read-only apart from the view counter; only active/published rows are exposed.
 */
@org.springframework.stereotype.Service
public class ServiceCatalogueService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ServiceRepository serviceRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final FaqRepository faqRepository;

    public ServiceCatalogueService(ServiceRepository serviceRepository,
                                   ServiceCategoryRepository categoryRepository,
                                   FaqRepository faqRepository) {
        this.serviceRepository = serviceRepository;
        this.categoryRepository = categoryRepository;
        this.faqRepository = faqRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAsc()
                .stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ServiceResponse> searchServices(String q, Long categoryId, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("name").ascending());
        String query = (q == null || q.isBlank()) ? null : q.trim();
        Page<Service> result = serviceRepository.searchActive(query, categoryId, pageable);
        return PageResponse.of(result, ServiceResponse::from);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listFeatured() {
        return serviceRepository.findByFeaturedTrueAndActiveTrue()
                .stream().map(ServiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listByCategory(Long categoryId) {
        return serviceRepository.findByCategoryCategoryIdAndActiveTrue(categoryId)
                .stream().map(ServiceResponse::from).toList();
    }

    /**
     * Returns an active service by slug and increments its view counter with an
     * atomic database UPDATE (view_count = view_count + 1), so concurrent views
     * of the same service cannot lose increments.
     */
    @Transactional
    public ServiceResponse getActiveServiceBySlug(String slug) {
        Service service = serviceRepository.findBySlugWithCategory(slug)
                .filter(s -> Boolean.TRUE.equals(s.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Service", slug));
        serviceRepository.incrementViewCount(service.getServiceId());
        long views = service.getViewCount() == null ? 0L : service.getViewCount();
        service.setViewCount(views + 1);
        return ServiceResponse.from(service);
    }

    @Transactional(readOnly = true)
    public List<FaqResponse> listPublishedFaqs(Long serviceId) {
        List<Faq> faqs = serviceId == null
                ? faqRepository.findByPublishedTrueOrderByDisplayOrderAsc()
                : faqRepository.findByServiceServiceIdAndPublishedTrueOrderByDisplayOrderAsc(serviceId);
        return faqs.stream().map(FaqResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ServiceCategory requireCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceCategory", categoryId));
    }
}
