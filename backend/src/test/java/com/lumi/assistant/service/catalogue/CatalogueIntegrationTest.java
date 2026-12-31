package com.lumi.assistant.service.catalogue;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.dto.catalogue.FaqRequest;
import com.lumi.assistant.entity.Faq;
import com.lumi.assistant.entity.Service;
import com.lumi.assistant.entity.ServiceCategory;
import com.lumi.assistant.repository.FaqRepository;
import com.lumi.assistant.repository.ServiceCategoryRepository;
import com.lumi.assistant.repository.ServiceRepository;
import com.lumi.assistant.service.audit.AuditService;
import com.lumi.assistant.service.audit.AuditWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for the Phase 3A catalogue queries and
 * constraints. These exercise the real JPA queries and the Hibernate mapping
 * against an in-memory database. They do NOT exercise Oracle 19c.
 */
@DataJpaTest
@Import({ServiceCatalogueService.class, AdminCatalogueService.class, AuditService.class, AuditWriter.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalogue_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
@Transactional
class CatalogueIntegrationTest {

    @Autowired ServiceCatalogueService service;
    @Autowired AdminCatalogueService admin;
    @Autowired ServiceRepository serviceRepository;
    @Autowired ServiceCategoryRepository categoryRepository;
    @Autowired FaqRepository faqRepository;

    ServiceCategory cat;
    Service lib;

    @BeforeEach
    void seed() {
        faqRepository.deleteAll();
        serviceRepository.deleteAll();
        categoryRepository.deleteAll();
        cat = new ServiceCategory();
        cat.setName("Academic");
        cat.setSlug("academic");
        cat.setActive(true);
        cat = categoryRepository.save(cat);
        lib = new Service();
        lib.setCategory(cat);
        lib.setName("Library");
        lib.setSlug("library");
        lib.setShortDesc("Book borrowing");
        lib.setActive(true);
        lib.setFeatured(false);
        lib = serviceRepository.save(lib);
    }

    @Test
    void viewCountIsIncrementedInDatabaseAndCategoryMapped() {
        var first = service.getActiveServiceBySlug("library");
        assertEquals("academic", first.getCategorySlug());
        var second = service.getActiveServiceBySlug("library");
        assertEquals(2L, second.getViewCount());
        Long views = serviceRepository.findBySlug("library").orElseThrow().getViewCount();
        assertEquals(2L, views);
    }

    @Test
    void searchFindsServiceAndTrimsQuery() {
        assertEquals(1, service.searchServices("lib", null, 0, 10).getContent().size());
        assertEquals(1, service.searchServices("  ", null, 0, 10).getContent().size());
        assertEquals(1, service.searchServices(null, cat.getCategoryId(), 0, 10).getContent().size());
        assertTrue(service.searchServices("nomatch", null, 0, 10).getContent().isEmpty());
    }

    @Test
    void inactiveServiceIsHiddenFromUsers() {
        lib.setActive(false);
        serviceRepository.save(lib);
        assertTrue(service.searchServices(null, null, 0, 10).getContent().isEmpty());
        assertTrue(service.listByCategory(cat.getCategoryId()).isEmpty());
        assertTrue(service.listFeatured().isEmpty());
    }

    @Test
    void onlyPublishedFaqsAreExposed() {
        Faq pub = new Faq();
        pub.setService(lib);
        pub.setQuestion("q1");
        pub.setAnswer("a1");
        pub.setPublished(true);
        Faq unpub = new Faq();
        unpub.setService(lib);
        unpub.setQuestion("q2");
        unpub.setAnswer("a2");
        unpub.setPublished(false);
        faqRepository.save(pub);
        faqRepository.save(unpub);
        assertEquals(1, service.listPublishedFaqs(lib.getServiceId()).size());
        assertEquals(1, service.listPublishedFaqs(null).size());
    }

    @Test
    void databaseRejectsDuplicateServiceNameAndSlug() {
        Service dupName = new Service();
        dupName.setCategory(cat);
        dupName.setName("Library");
        dupName.setSlug("library-2");
        assertThrows(DataIntegrityViolationException.class, () -> serviceRepository.saveAndFlush(dupName));

        Service dupSlug = new Service();
        dupSlug.setCategory(cat);
        dupSlug.setName("Library 2");
        dupSlug.setSlug("library");
        assertThrows(DataIntegrityViolationException.class, () -> serviceRepository.saveAndFlush(dupSlug));
    }

    @Test
    void applicationRejectsCaseInsensitiveDuplicateServiceName() {
        var req = new com.lumi.assistant.dto.catalogue.ServiceRequest();
        req.setCategoryId(cat.getCategoryId());
        req.setName("LIBRARY");
        req.setSlug("library-2");
        assertThrows(ConflictException.class,
                () -> admin.createService(req, null));
    }

    @Test
    void categoryDeleteIsBlockedEvenWhenOnlyInactiveServicesRemain() {
        lib.setActive(false);
        serviceRepository.save(lib);
        assertThrows(ConflictException.class, () -> admin.deleteCategory(cat.getCategoryId(), null));
        assertTrue(categoryRepository.findById(cat.getCategoryId()).isPresent());
    }

    @Test
    void serviceDeleteIsBlockedWhileFaqsExist() {
        Faq f = new Faq();
        f.setService(lib);
        f.setQuestion("q");
        f.setAnswer("a");
        f.setPublished(true);
        faqRepository.save(f);
        assertThrows(ConflictException.class, () -> admin.deleteService(lib.getServiceId(), null));
        assertTrue(serviceRepository.findById(lib.getServiceId()).isPresent());
        assertEquals(1, faqRepository.count());
    }

    @Test
    void faqUpdateWithNullServiceIdDetachesToGlobal() {
        Faq f = new Faq();
        f.setService(lib);
        f.setQuestion("q");
        f.setAnswer("a");
        f = faqRepository.save(f);
        FaqRequest r = new FaqRequest();
        r.setQuestion("q");
        r.setAnswer("a");
        var out = admin.updateFaq(f.getFaqId(), r, null);
        assertNull(out.getServiceId());
        assertNull(faqRepository.findById(f.getFaqId()).orElseThrow().getService());
    }
}
