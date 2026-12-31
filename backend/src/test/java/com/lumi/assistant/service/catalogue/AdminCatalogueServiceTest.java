package com.lumi.assistant.service.catalogue;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.catalogue.CategoryRequest;
import com.lumi.assistant.dto.catalogue.FaqRequest;
import com.lumi.assistant.dto.catalogue.ServiceRequest;
import com.lumi.assistant.entity.Faq;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.repository.FaqRepository;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminCatalogueServiceTest {

    private ServiceCategoryRepository categoryRepository;
    private ServiceRepository serviceRepository;
    private FaqRepository faqRepository;
    private AuditService auditService;
    private AdminCatalogueService service;
    private final AuditActor actor = AuditActor.of(1L, "admin@example.com");

    @BeforeEach
    void setUp() {
        categoryRepository = mock(ServiceCategoryRepository.class);
        serviceRepository = mock(ServiceRepository.class);
        faqRepository = mock(FaqRepository.class);
        auditService = mock(AuditService.class);
        service = new AdminCatalogueService(categoryRepository, serviceRepository, faqRepository, auditService);
    }

    private static CategoryRequest catReq(String name, String slug) {
        CategoryRequest r = new CategoryRequest();
        r.setName(name);
        r.setSlug(slug);
        return r;
    }

    private static ServiceRequest svcReq(Long categoryId, String name, String slug) {
        ServiceRequest r = new ServiceRequest();
        r.setCategoryId(categoryId);
        r.setName(name);
        r.setSlug(slug);
        return r;
    }

    @Test
    void createCategoryRejectsDuplicateName() {
        when(categoryRepository.existsByNameIgnoreCase("Academic")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createCategory(catReq("Academic", "academic"), actor));
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCategoryRejectsDuplicateSlug() {
        when(categoryRepository.existsByNameIgnoreCase("Academic")).thenReturn(false);
        when(categoryRepository.existsBySlugIgnoreCase("academic")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createCategory(catReq("Academic", "academic"), actor));
    }

    @Test
    void createCategorySavesAndAudits() {
        when(categoryRepository.existsByNameIgnoreCase(anyString())).thenReturn(false);
        when(categoryRepository.existsBySlugIgnoreCase(anyString())).thenReturn(false);
        when(categoryRepository.save(any())).thenAnswer(inv -> {
            ServiceCategory c = inv.getArgument(0);
            c.setCategoryId(10L);
            return c;
        });
        var r = service.createCategory(catReq(" Academic ", "academic"), actor);
        assertEquals(10L, r.getCategoryId());
        assertEquals("Academic", r.getName());
        verify(auditService).success(eq(actor), eq("CATEGORY_CREATE"), anyString(), anyString(), eq(10L), anyString());
    }

    @Test
    void updateCategoryRejectsSlugTakenByAnother() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setName("Academic");
        c.setSlug("academic");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        when(categoryRepository.existsBySlugIgnoreCase("other")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.updateCategory(1L, catReq("Academic", "other"), actor));
    }

    @Test
    void updateCategoryAllowsKeepingOwnSlug() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setName("Academic");
        c.setSlug("academic");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        var r = service.updateCategory(1L, catReq("Academic", "academic"), actor);
        assertEquals("academic", r.getSlug());
        verify(categoryRepository, never()).existsBySlug(anyString());
    }

    @Test
    void deleteCategoryBlockedWhenActiveServicesExist() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setSlug("academic");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        when(serviceRepository.findByCategoryCategoryId(1L)).thenReturn(List.of(new Service()));
        assertThrows(ConflictException.class, () -> service.deleteCategory(1L, actor));
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void deleteCategoryDeletesAndAudits() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setSlug("academic");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        when(serviceRepository.findByCategoryCategoryId(1L)).thenReturn(List.of());
        service.deleteCategory(1L, actor);
        verify(categoryRepository).delete(c);
        verify(auditService).success(eq(actor), eq("CATEGORY_DELETE"), anyString(), anyString(), eq(1L), anyString());
    }

    @Test
    void createServiceRejectsDuplicateSlug() {
        when(serviceRepository.existsByNameIgnoreCase("Library")).thenReturn(false);
        when(serviceRepository.existsBySlugIgnoreCase("library")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createService(svcReq(1L, "Library", "library"), actor));
    }

    @Test
    void createServiceRejectsDuplicateName() {
        when(serviceRepository.existsByNameIgnoreCase("Library")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createService(svcReq(1L, "Library", "library"), actor));
        verify(serviceRepository, never()).save(any());
    }

    @Test
    void createServiceRequiresExistingCategory() {
        when(serviceRepository.existsByNameIgnoreCase("Library")).thenReturn(false);
        when(serviceRepository.existsBySlugIgnoreCase("library")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.createService(svcReq(1L, "Library", "library"), actor));
    }

    @Test
    void createServiceDefaultsAndAudits() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        when(serviceRepository.existsByNameIgnoreCase("Library")).thenReturn(false);
        when(serviceRepository.existsBySlugIgnoreCase("library")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        when(serviceRepository.save(any())).thenAnswer(inv -> {
            Service s = inv.getArgument(0);
            s.setServiceId(20L);
            return s;
        });
        var r = service.createService(svcReq(1L, " Library ", "library"), actor);
        assertEquals(20L, r.getServiceId());
        assertEquals("AVAILABLE", r.getAvailability());
        assertEquals(Boolean.TRUE, r.getActive());
        assertEquals(Boolean.FALSE, r.getFeatured());
        verify(auditService).success(eq(actor), eq("SERVICE_CREATE"), anyString(), anyString(), eq(20L), anyString());
    }

    @Test
    void updateServiceRejectsSlugTakenByAnother() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setName("Library");
        s.setSlug("library");
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(serviceRepository.existsBySlugIgnoreCase("other")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.updateService(2L, svcReq(1L, "Library", "other"), actor));
    }

    @Test
    void updateServiceRejectsNameTakenByAnother() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setName("Library");
        s.setSlug("library");
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(serviceRepository.existsByNameIgnoreCaseAndServiceIdNot("Other", 2L)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.updateService(2L, svcReq(1L, "Other", "library"), actor));
    }

    @Test
    void updateServiceAllowsKeepingOwnName() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setName("Library");
        s.setSlug("library");
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        var r = service.updateService(2L, svcReq(1L, "Library", "library"), actor);
        assertEquals("Library", r.getName());
        verify(serviceRepository, never()).existsByNameAndServiceIdNot(anyString(), anyLong());
    }

    @Test
    void setServicePublishedTogglesAndAudits() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setSlug("library");
        s.setActive(true);
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        var r = service.setServicePublished(2L, false, actor);
        assertEquals(Boolean.FALSE, r.getActive());
        verify(auditService).success(eq(actor), eq("SERVICE_UNPUBLISH"), anyString(), anyString(), eq(2L), anyString());
    }

    @Test
    void updateServiceAllowsKeepingOwnSlug() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setName("Library");
        s.setSlug("library");
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(c));
        var r = service.updateService(2L, svcReq(1L, "Library", "library"), actor);
        assertEquals("library", r.getSlug());
        verify(serviceRepository, never()).existsBySlug(anyString());
    }

    @Test
    void deleteServiceBlockedWhenFaqsExist() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setSlug("library");
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(faqRepository.findByServiceServiceIdOrderByDisplayOrderAsc(2L))
                .thenReturn(List.of(new Faq()));
        assertThrows(ConflictException.class, () -> service.deleteService(2L, actor));
        verify(serviceRepository, never()).delete(any());
    }

    @Test
    void deleteServiceDeletesAndAuditsWhenNoFaqs() {
        Service s = new Service();
        s.setServiceId(2L);
        s.setSlug("library");
        when(serviceRepository.findById(2L)).thenReturn(Optional.of(s));
        when(faqRepository.findByServiceServiceIdOrderByDisplayOrderAsc(2L)).thenReturn(List.of());
        service.deleteService(2L, actor);
        verify(serviceRepository).delete(s);
        verify(auditService).success(eq(actor), eq("SERVICE_DELETE"), anyString(), anyString(), eq(2L), anyString());
    }

    @Test
    void deleteServiceMissingIsNotFound() {
        when(serviceRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteService(9L, actor));
    }

    @Test
    void createFaqRequiresExistingService() {
        FaqRequest r = new FaqRequest();
        r.setServiceId(5L);
        r.setQuestion("Q?");
        r.setAnswer("A");
        when(serviceRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.createFaq(r, actor));
    }

    @Test
    void createFaqSavesAndAudits() {
        FaqRequest r = new FaqRequest();
        r.setQuestion(" Q? ");
        r.setAnswer("A");
        when(faqRepository.save(any())).thenAnswer(inv -> {
            Faq f = inv.getArgument(0);
            f.setFaqId(30L);
            return f;
        });
        var out = service.createFaq(r, actor);
        assertEquals(30L, out.getFaqId());
        assertEquals("Q?", out.getQuestion());
        assertEquals(Boolean.TRUE, out.getPublished());
        verify(auditService).success(eq(actor), eq("FAQ_CREATE"), anyString(), anyString(), eq(30L), anyString());
    }

    @Test
    void updateFaqClearsServiceWhenNull() {
        Faq f = new Faq();
        f.setFaqId(3L);
        f.setService(new Service());
        when(faqRepository.findById(3L)).thenReturn(Optional.of(f));
        FaqRequest r = new FaqRequest();
        r.setQuestion("Q?");
        r.setAnswer("A");
        var out = service.updateFaq(3L, r, actor);
        assertNull(out.getServiceId());
    }

    @Test
    void setFaqPublishedToggles() {
        Faq f = new Faq();
        f.setFaqId(3L);
        f.setPublished(true);
        when(faqRepository.findById(3L)).thenReturn(Optional.of(f));
        assertEquals(Boolean.FALSE, service.setFaqPublished(3L, false, actor).getPublished());
    }

    @Test
    void deleteFaqMissingIsNotFound() {
        when(faqRepository.findById(4L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.deleteFaq(4L, actor));
    }
}
