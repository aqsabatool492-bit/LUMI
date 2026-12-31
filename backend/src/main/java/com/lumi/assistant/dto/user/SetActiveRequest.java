package com.lumi.assistant.dto.user;

import jakarta.validation.constraints.NotNull;

/** Request body for activating/deactivating a user (admin). */
public class SetActiveRequest {

    @NotNull(message = "active is required")
    private Boolean active;

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
