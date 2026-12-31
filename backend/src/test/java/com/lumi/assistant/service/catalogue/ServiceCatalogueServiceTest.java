package com.lumi.assistant.service.catalogue;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.entity.Faq;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.repository.FaqRepository;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServiceCatalogueServiceTest {

    private ServiceRepository serviceRepository;
    private ServiceCategoryRepository categoryRepository;
    private FaqRepository faqRepository;
    private ServiceCatalogueService service;

    @BeforeEach
    void setUp() {
        serviceRepository = mock(ServiceRepository.class);
        categoryRepository = mock(ServiceCategoryRepository.class);
        faqRepository = mock(FaqRepository.class);
        service = new ServiceCatalogueService(serviceRepository, categoryRepository, faqRepository);
    }

    private static Service svc(Long id, String slug, boolean active) {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setName("Academic");
        c.setSlug("academic");
        Service s = new Service();
        s.setServiceId(id);
        s.setCategory(c);
        s.setName("Library");
        s.setSlug(slug);
        s.setActive(active);
        s.setViewCount(4L);
        return s;
    }

    @Test
    void searchClampsPageSizeAndTrimsQuery() {
        when(serviceRepository.searchActive(eq("lib"), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(svc(1L, "library", true)), PageRequest.of(0, 50), 1));
        PageResponse<ServiceResponse> r = service.searchServices("  lib  ", null, -3, 500);
        assertEquals(1, r.getContent().size());
        assertEquals(0, r.getPage());
        assertEquals(50, r.getSize());
        verify(serviceRepository).searchActive(eq("lib"), isNull(), any());
    }

    @Test
    void blankQueryBecomesNull() {
        when(serviceRepository.searchActive(isNull(), eq(2L), any()))
                .thenReturn(new PageImpl<>(List.of()));
        service.searchServices("   ", 2L, 0, 10);
        verify(serviceRepository).searchActive(isNull(), eq(2L), any());
    }

    @Test
    void getActiveServiceIncrementsViewCountAtomically() {
        when(serviceRepository.findBySlugWithCategory("library")).thenReturn(Optional.of(svc(1L, "library", true)));
        when(serviceRepository.incrementViewCount(1L)).thenReturn(1);
        ServiceResponse r = service.getActiveServiceBySlug("library");
        assertEquals(5L, r.getViewCount());
        verify(serviceRepository).incrementViewCount(1L);
    }

    @Test
    void inactiveServiceIsNotFound() {
        when(serviceRepository.findBySlugWithCategory("library")).thenReturn(Optional.of(svc(1L, "library", false)));
        assertThrows(ResourceNotFoundException.class, () -> service.getActiveServiceBySlug("library"));
    }

    @Test
    void missingServiceIsNotFound() {
        when(serviceRepository.findBySlugWithCategory("nope")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getActiveServiceBySlug("nope"));
    }

    @Test
    void listPublishedFaqsForService() {
        Faq f = new Faq();
        f.setFaqId(3L);
        f.setQuestion("Q?");
        f.setAnswer("A");
        f.setPublished(true);
        when(faqRepository.findByServiceServiceIdAndPublishedTrueOrderByDisplayOrderAsc(9L))
                .thenReturn(List.of(f));
        assertEquals(1, service.listPublishedFaqs(9L).size());
    }

    @Test
    void listPublishedFaqsWithoutServiceUsesAll() {
        when(faqRepository.findByPublishedTrueOrderByDisplayOrderAsc()).thenReturn(List.of());
        assertTrue(service.listPublishedFaqs(null).isEmpty());
        verify(faqRepository).findByPublishedTrueOrderByDisplayOrderAsc();
    }

    @Test
    void listActiveCategoriesMapsEntities() {
        ServiceCategory c = new ServiceCategory();
        c.setCategoryId(1L);
        c.setName("Academic");
        c.setSlug("academic");
        when(categoryRepository.findByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(c));
        assertEquals("academic", service.listActiveCategories().get(0).getSlug());
    }

    @Test
    void requireCategoryThrowsWhenMissing() {
        when(categoryRepository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.requireCategory(5L));
    }
}
