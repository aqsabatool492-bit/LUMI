package com.lumi.assistant.service.catalogue;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.catalogue.CategoryRequest;
import com.lumi.assistant.dto.catalogue.CategoryResponse;
import com.lumi.assistant.dto.catalogue.FaqRequest;
import com.lumi.assistant.dto.catalogue.FaqResponse;
import com.lumi.assistant.dto.catalogue.ServiceRequest;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.entity.Faq;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.repository.FaqRepository;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin content management (A3): categories, services and FAQs.
 * Every mutation is audited; duplicate names/slugs are rejected with 409.
 */
@org.springframework.stereotype.Service
public class AdminCatalogueService {

    private static final String MODULE = "CONTENT_MANAGEMENT";

    private final ServiceCategoryRepository categoryRepository;
    private final ServiceRepository serviceRepository;
    private final FaqRepository faqRepository;
    private final AuditService auditService;

    public AdminCatalogueService(ServiceCategoryRepository categoryRepository,
                                 ServiceRepository serviceRepository,
                                 FaqRepository faqRepository,
                                 AuditService auditService) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.faqRepository = faqRepository;
        this.auditService = auditService;
    }

    // ---------- Categories ----------

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAllCategories() {
        return categoryRepository.findAll().stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest req, AuditActor actor) {
        if (categoryRepository.existsByNameIgnoreCase(req.getName().trim())) {
            throw new ConflictException("Category name already exists");
        }
        if (categoryRepository.existsBySlugIgnoreCase(req.getSlug().trim())) {
            throw new ConflictException("Category slug already exists");
        }
        ServiceCategory c = new ServiceCategory();
        c.setName(req.getName().trim());
        c.setSlug(req.getSlug().trim());
        c.setDescription(req.getDescription());
        c.setIcon(req.getIcon());
        c.setDisplayOrder(req.getDisplayOrder() == null ? 0 : req.getDisplayOrder());
        c.setActive(req.getActive() == null ? Boolean.TRUE : req.getActive());
        ServiceCategory saved = categoryRepository.save(c);
        auditService.success(actor, "CATEGORY_CREATE", MODULE, "ServiceCategory",
                saved.getCategoryId(), "Created category " + saved.getSlug());
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategoryRequest req, AuditActor actor) {
        ServiceCategory c = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceCategory", categoryId));
        String newName = req.getName().trim();
        String newSlug = req.getSlug().trim();
        if (!newName.equalsIgnoreCase(c.getName()) && categoryRepository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Category name already exists");
        }
        if (!newSlug.equalsIgnoreCase(c.getSlug()) && categoryRepository.existsBySlugIgnoreCase(newSlug)) {
            throw new ConflictException("Category slug already exists");
        }
        c.setName(newName);
        c.setSlug(newSlug);
        c.setDescription(req.getDescription());
        c.setIcon(req.getIcon());
        if (req.getDisplayOrder() != null) c.setDisplayOrder(req.getDisplayOrder());
        if (req.getActive() != null) c.setActive(req.getActive());
        auditService.success(actor, "CATEGORY_UPDATE", MODULE, "ServiceCategory",
                c.getCategoryId(), "Updated category " + c.getSlug());
        return CategoryResponse.from(c);
    }

    @Transactional
    public void deleteCategory(Long categoryId, AuditActor actor) {
        ServiceCategory c = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("ServiceCategory", categoryId));
        // fk_services_category has no ON DELETE clause (Oracle NO ACTION), so a
        // category with ANY service row (active or inactive) cannot be deleted.
        // Check all services so the caller gets a 409 instead of a 500 FK error.
        if (!serviceRepository.findByCategoryCategoryId(categoryId).isEmpty()) {
            throw new ConflictException("Category still has services; delete or reassign them first");
        }
        categoryRepository.delete(c);
        auditService.success(actor, "CATEGORY_DELETE", MODULE, "ServiceCategory",
                categoryId, "Deleted category " + c.getSlug());
    }

    // ---------- Services ----------

    @Transactional(readOnly = true)
    public List<ServiceResponse> listAllServices() {
        return serviceRepository.findAll().stream().map(ServiceResponse::from).toList();
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest req, AuditActor actor) {
        String name = req.getName().trim();
        if (serviceRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Service name already exists");
        }
        if (serviceRepository.existsBySlugIgnoreCase(req.getSlug().trim())) {
            throw new ConflictException("Service slug already exists");
        }
        ServiceCategory category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("ServiceCategory", req.getCategoryId()));
        Service s = new Service();
        s.setCategory(category);
        s.setName(name);
        s.setSlug(req.getSlug().trim());
        s.setShortDesc(req.getShortDesc());
        s.setDescription(req.getDescription());
        s.setIcon(req.getIcon());
        s.setAvailability(req.getAvailability() == null ? "AVAILABLE" : req.getAvailability());
        s.setActive(req.getActive() == null ? Boolean.TRUE : req.getActive());
        s.setFeatured(req.getFeatured() == null ? Boolean.FALSE : req.getFeatured());
        s.setCreatedBy(actor == null ? null : actor.actorId());
        Service saved = serviceRepository.save(s);
        auditService.success(actor, "SERVICE_CREATE", MODULE, "Service",
                saved.getServiceId(), "Created service " + saved.getSlug());
        return ServiceResponse.from(saved);
    }

    @Transactional
    public ServiceResponse updateService(Long serviceId, ServiceRequest req, AuditActor actor) {
        Service s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", serviceId));
        String newName = req.getName().trim();
        String newSlug = req.getSlug().trim();
        if (!newName.equalsIgnoreCase(s.getName())
                && serviceRepository.existsByNameIgnoreCaseAndServiceIdNot(newName, serviceId)) {
            throw new ConflictException("Service name already exists");
        }
        if (!newSlug.equalsIgnoreCase(s.getSlug()) && serviceRepository.existsBySlugIgnoreCase(newSlug)) {
            throw new ConflictException("Service slug already exists");
        }
        ServiceCategory category = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("ServiceCategory", req.getCategoryId()));
        s.setCategory(category);
        s.setName(newName);
        s.setSlug(newSlug);
        s.setShortDesc(req.getShortDesc());
        s.setDescription(req.getDescription());
        s.setIcon(req.getIcon());
        if (req.getAvailability() != null) s.setAvailability(req.getAvailability());
        if (req.getActive() != null) s.setActive(req.getActive());
        if (req.getFeatured() != null) s.setFeatured(req.getFeatured());
        auditService.success(actor, "SERVICE_UPDATE", MODULE, "Service",
                s.getServiceId(), "Updated service " + s.getSlug());
        return ServiceResponse.from(s);
    }

    @Transactional
    public ServiceResponse setServicePublished(Long serviceId, boolean active, AuditActor actor) {
        Service s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", serviceId));
        s.setActive(active);
        auditService.success(actor, active ? "SERVICE_PUBLISH" : "SERVICE_UNPUBLISH", MODULE,
                "Service", s.getServiceId(), "Service " + s.getSlug() + " active=" + active);
        return ServiceResponse.from(s);
    }

    @Transactional
    public void deleteService(Long serviceId, AuditActor actor) {
        Service s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", serviceId));
        // FAQs are historical content: fk_faqs_service is ON DELETE CASCADE, so a
        // hard delete would silently remove them. Refuse instead of losing data.
        if (!faqRepository.findByServiceServiceIdOrderByDisplayOrderAsc(serviceId).isEmpty()) {
            throw new ConflictException("Service still has FAQs; delete or reassign them first");
        }
        serviceRepository.delete(s);
        auditService.success(actor, "SERVICE_DELETE", MODULE, "Service",
                serviceId, "Deleted service " + s.getSlug());
    }

    // ---------- FAQs ----------

    @Transactional(readOnly = true)
    public List<FaqResponse> listFaqs(Long serviceId) {
        List<Faq> faqs = serviceId == null
                ? faqRepository.findAll()
                : faqRepository.findByServiceServiceIdOrderByDisplayOrderAsc(serviceId);
        return faqs.stream().map(FaqResponse::from).toList();
    }

    @Transactional
    public FaqResponse createFaq(FaqRequest req, AuditActor actor) {
        Faq f = new Faq();
        if (req.getServiceId() != null) {
            Service service = serviceRepository.findById(req.getServiceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Service", req.getServiceId()));
            f.setService(service);
        }
        f.setQuestion(req.getQuestion().trim());
        f.setAnswer(req.getAnswer());
        f.setDisplayOrder(req.getDisplayOrder() == null ? 0 : req.getDisplayOrder());
        f.setPublished(req.getPublished() == null ? Boolean.TRUE : req.getPublished());
        f.setCreatedBy(actor == null ? null : actor.actorId());
        Faq saved = faqRepository.save(f);
        auditService.success(actor, "FAQ_CREATE", MODULE, "Faq",
                saved.getFaqId(), "Created FAQ");
        return FaqResponse.from(saved);
    }

    /**
     * Full-replace update of an FAQ.
     *
     * <p>API contract for {@code serviceId}: a non-null id attaches the FAQ to
     * that service (404 if it does not exist); a {@code null} id <b>detaches</b>
     * the FAQ from any service, making it a global FAQ (returned by
     * {@code listPublishedFaqs(null)}). This is intentional and matches
     * {@code createFaq}, where a null id also creates a global FAQ. The request
     * cannot express "leave the service unchanged" — the client must resend the
     * current {@code serviceId} to keep the attachment.</p>
     */
    @Transactional
    public FaqResponse updateFaq(Long faqId, FaqRequest req, AuditActor actor) {
        Faq f = faqRepository.findById(faqId)
                .orElseThrow(() -> new ResourceNotFoundException("Faq", faqId));
        if (req.getServiceId() != null) {
            Service service = serviceRepository.findById(req.getServiceId())
                    .orElseThrow(() -> new ResourceNotFoundException("Service", req.getServiceId()));
            f.setService(service);
        } else {
            f.setService(null);
        }
        f.setQuestion(req.getQuestion().trim());
        f.setAnswer(req.getAnswer());
        if (req.getDisplayOrder() != null) f.setDisplayOrder(req.getDisplayOrder());
        if (req.getPublished() != null) f.setPublished(req.getPublished());
        auditService.success(actor, "FAQ_UPDATE", MODULE, "Faq", f.getFaqId(), "Updated FAQ");
        return FaqResponse.from(f);
    }

    @Transactional
    public FaqResponse setFaqPublished(Long faqId, boolean published, AuditActor actor) {
        Faq f = faqRepository.findById(faqId)
                .orElseThrow(() -> new ResourceNotFoundException("Faq", faqId));
        f.setPublished(published);
        auditService.success(actor, published ? "FAQ_PUBLISH" : "FAQ_UNPUBLISH", MODULE,
                "Faq", f.getFaqId(), "FAQ published=" + published);
        return FaqResponse.from(f);
    }

    @Transactional
    public void deleteFaq(Long faqId, AuditActor actor) {
        Faq f = faqRepository.findById(faqId)
                .orElseThrow(() -> new ResourceNotFoundException("Faq", faqId));
        faqRepository.delete(f);
        auditService.success(actor, "FAQ_DELETE", MODULE, "Faq", faqId, "Deleted FAQ");
    }
}
