package com.lumi.assistant.dto.catalogue;

import com.lumi.assistant.entity.ServiceCategory;

public class CategoryResponse {
    private Long categoryId;
    private String name;
    private String slug;
    private String description;
    private String icon;
    private Integer displayOrder;
    private Boolean active;

    public static CategoryResponse from(ServiceCategory c) {
        CategoryResponse r = new CategoryResponse();
        r.categoryId = c.getCategoryId();
        r.name = c.getName();
        r.slug = c.getSlug();
        r.description = c.getDescription();
        r.icon = c.getIcon();
        r.displayOrder = c.getDisplayOrder();
        r.active = c.getActive();
        return r;
    }

    public Long getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getIcon() { return icon; }
    public Integer getDisplayOrder() { return displayOrder; }
    public Boolean getActive() { return active; }
}
