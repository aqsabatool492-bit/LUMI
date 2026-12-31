package com.lumi.assistant.dto.dialogflow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Minimal Dialogflow ES webhook request body.
 *
 * <p>Dialogflow ES posts a JSON object with {@code queryResult} (and
 * {@code session}). Only the fields the LUMI fulfillment needs are mapped;
 * unknown fields are ignored so a Dialogflow version change does not break
 * deserialization.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class WebhookRequestDto {

    private String session;
    private String responseId;
    private QueryResult queryResult;

    public String getSession() { return session; }
    public void setSession(String session) { this.session = session; }

    public String getResponseId() { return responseId; }
    public void setResponseId(String responseId) { this.responseId = responseId; }

    public QueryResult getQueryResult() { return queryResult; }
    public void setQueryResult(QueryResult queryResult) { this.queryResult = queryResult; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class QueryResult {
        private String queryText;
        private String action;
        private String fulfillmentText;
        private Boolean allRequiredParamsPresent;
        private Map<String, Object> parameters;
        private Intent intent;

        public String getQueryText() { return queryText; }
        public void setQueryText(String queryText) { this.queryText = queryText; }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }

        public String getFulfillmentText() { return fulfillmentText; }
        public void setFulfillmentText(String fulfillmentText) { this.fulfillmentText = fulfillmentText; }

        public Boolean getAllRequiredParamsPresent() { return allRequiredParamsPresent; }
        public void setAllRequiredParamsPresent(Boolean v) { this.allRequiredParamsPresent = v; }

        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }

        public Intent getIntent() { return intent; }
        public void setIntent(Intent intent) { this.intent = intent; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Intent {
        private String name;
        private String displayName;
        @JsonProperty("isFallback")
        private Boolean fallback;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }

        public Boolean getFallback() { return fallback; }
        public void setFallback(Boolean fallback) { this.fallback = fallback; }
    }
}
