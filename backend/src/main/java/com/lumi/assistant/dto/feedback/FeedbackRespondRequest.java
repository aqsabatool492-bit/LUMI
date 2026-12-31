package com.lumi.assistant.dto.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request body for an admin response to feedback. */
public class FeedbackRespondRequest {

    @NotBlank(message = "Response is required")
    @Size(max = 4000, message = "Response must be at most 4000 characters")
    private String response;

    @Pattern(regexp = "NEW|REVIEWED|IN_PROGRESS|RESOLVED|DISMISSED",
            message = "Status must be NEW, REVIEWED, IN_PROGRESS, RESOLVED or DISMISSED")
    private String status;

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
