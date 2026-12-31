package com.lumi.assistant.dto.catalogue;

import com.lumi.assistant.entity.Faq;

public class FaqResponse {
    private Long faqId;
    private Long serviceId;
    private String question;
    private String answer;
    private Integer displayOrder;
    private Boolean published;

    public static FaqResponse from(Faq f) {
        FaqResponse r = new FaqResponse();
        r.faqId = f.getFaqId();
        r.serviceId = f.getService() == null ? null : f.getService().getServiceId();
        r.question = f.getQuestion();
        r.answer = f.getAnswer();
        r.displayOrder = f.getDisplayOrder();
        r.published = f.getPublished();
        return r;
    }

    public Long getFaqId() { return faqId; }
    public Long getServiceId() { return serviceId; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public Integer getDisplayOrder() { return displayOrder; }
    public Boolean getPublished() { return published; }
}
