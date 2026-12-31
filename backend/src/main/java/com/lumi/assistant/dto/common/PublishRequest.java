package com.lumi.assistant.dto.common;

import jakarta.validation.constraints.NotNull;

/** Request body for publish/unpublish toggles (admin). */
public class PublishRequest {

    @NotNull(message = "published is required")
    private Boolean published;

    public Boolean getPublished() { return published; }
    public void setPublished(Boolean published) { this.published = published; }
}
