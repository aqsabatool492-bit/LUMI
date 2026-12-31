package com.lumi.assistant.dto.catalogue;

import com.lumi.assistant.entity.Service;

import java.time.LocalDateTime;

public class ServiceResponse {
    private Long serviceId;
    private Long categoryId;
    private String categoryName;
    private String categorySlug;
    private String name;
    private String slug;
    private String shortDesc;
    private String description;
    private String icon;
    private String availability;
    private Boolean active;
    private Boolean featured;
    private Long viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ServiceResponse from(Service s) {
        ServiceResponse r = new ServiceResponse();
        r.serviceId = s.getServiceId();
        if (s.getCategory() != null) {
            r.categoryId = s.getCategory().getCategoryId();
            r.categoryName = s.getCategory().getName();
            r.categorySlug = s.getCategory().getSlug();
        }
        r.name = s.getName();
        r.slug = s.getSlug();
        r.shortDesc = s.getShortDesc();
        r.description = s.getDescription();
        r.icon = s.getIcon();
        r.availability = s.getAvailability();
        r.active = s.getActive();
        r.featured = s.getFeatured();
        r.viewCount = s.getViewCount();
        r.createdAt = s.getCreatedAt();
        r.updatedAt = s.getUpdatedAt();
        return r;
    }

    public Long getServiceId() { return serviceId; }
    public Long getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public String getCategorySlug() { return categorySlug; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getShortDesc() { return shortDesc; }
    public String getDescription() { return description; }
    public String getIcon() { return icon; }
    public String getAvailability() { return availability; }
    public Boolean getActive() { return active; }
    public Boolean getFeatured() { return featured; }
    public Long getViewCount() { return viewCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
