package com.lumi.assistant.service.catalogue;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 (MODE=Oracle) integration tests for the U3 catalogue queries. These do
 * NOT exercise Oracle 19c.
 */
@DataJpaTest
@Import(ServiceCatalogueService.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalogue_it;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class CatalogueQueryIntegrationTest {

    @Autowired ServiceCatalogueService service;
    @Autowired ServiceCategoryRepository categoryRepository;
    @Autowired ServiceRepository serviceRepository;
    @Autowired FaqRepository faqRepository;

    ServiceCategory identity;
    ServiceCategory housing;
    Service passport;
    Service licence;

    @BeforeEach
    void seed() {
        faqRepository.deleteAll();
        serviceRepository.deleteAll();
        categoryRepository.deleteAll();

        identity = new ServiceCategory();
        identity.setName("Identity");
        identity.setSlug("identity");
        identity.setDisplayOrder(1);
        identity.setActive(Boolean.TRUE);
        identity = categoryRepository.save(identity);

        housing = new ServiceCategory();
        housing.setName("Housing");
        housing.setSlug("housing");
        housing.setDisplayOrder(2);
        housing.setActive(Boolean.TRUE);
        housing = categoryRepository.save(housing);

        passport = new Service();
        passport.setCategory(identity);
        passport.setName("Passport renewal");
        passport.setSlug("passport-renewal");
        passport.setShortDesc("Renew a passport");
        passport.setAvailability("AVAILABLE");
        passport.setActive(Boolean.TRUE);
        passport.setFeatured(Boolean.TRUE);
        passport = serviceRepository.save(passport);

        licence = new Service();
        licence.setCategory(housing);
        licence.setName("Driving licence");
        licence.setSlug("driving-licence");
        licence.setShortDesc("Apply for a licence");
        licence.setAvailability("AVAILABLE");
        licence.setActive(Boolean.FALSE);
        licence.setFeatured(Boolean.FALSE);
        licence = serviceRepository.save(licence);
    }

    @Test
    void listsOnlyActiveCategoriesOrderedByDisplayOrder() {
        List<CategoryResponse> cats = service.listActiveCategories();
        assertEquals(List.of("Identity", "Housing"), cats.stream().map(CategoryResponse::getName).toList());
    }

    @Test
    void searchReturnsOnlyActiveServicesAndMatchesQuery() {
        PageResponse<ServiceResponse> result = service.searchServices("passport", null, 0, 20);
        assertEquals(1, result.getTotalElements());
        assertEquals("Passport renewal", result.getContent().get(0).getName());

        PageResponse<ServiceResponse> inactive = service.searchServices("licence", null, 0, 20);
        assertEquals(0, inactive.getTotalElements());
    }

    @Test
    void searchFiltersByCategory() {
        PageResponse<ServiceResponse> result = service.searchServices(null, housing.getCategoryId(), 0, 20);
        assertEquals(0, result.getTotalElements());
    }

    @Test
    void slugsLookupIncrementsViewCount() {
        ServiceResponse afterFirst = service.getActiveServiceBySlug("passport-renewal");
        assertEquals(1L, afterFirst.getViewCount());
        service.getActiveServiceBySlug("passport-renewal");
        Service reloaded = serviceRepository.findById(passport.getServiceId()).orElseThrow();
        assertEquals(2L, reloaded.getViewCount());
    }

    @Test
    void publishedFaqsAreScopedByService() {
        Faq shown = new Faq();
        shown.setService(passport);
        shown.setQuestion("How long?");
        shown.setAnswer("Ten working days.");
        shown.setDisplayOrder(1);
        shown.setPublished(Boolean.TRUE);
        faqRepository.save(shown);

        Faq hidden = new Faq();
        hidden.setService(passport);
        hidden.setQuestion("Draft question");
        hidden.setAnswer("Not published.");
        hidden.setDisplayOrder(2);
        hidden.setPublished(Boolean.FALSE);
        faqRepository.save(hidden);

        List<FaqResponse> faqs = service.listPublishedFaqs(passport.getServiceId());
        assertEquals(1, faqs.size());
        assertEquals("How long?", faqs.get(0).getQuestion());
    }

    @Test
    void featuredServicesAreOnlyActiveFeaturedOnes() {
        List<ServiceResponse> featured = service.listFeatured();
        assertEquals(1, featured.size());
        assertEquals("passport-renewal", featured.get(0).getSlug());
    }
}
