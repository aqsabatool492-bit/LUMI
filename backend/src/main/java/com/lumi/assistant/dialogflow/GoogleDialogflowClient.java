package com.lumi.assistant.dialogflow;

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.dialogflow.v2.DetectIntentRequest;
import com.google.cloud.dialogflow.v2.DetectIntentResponse;
import com.google.cloud.dialogflow.v2.QueryInput;
import com.google.cloud.dialogflow.v2.QueryResult;
import com.google.cloud.dialogflow.v2.SessionName;
import com.google.cloud.dialogflow.v2.SessionsClient;
import com.google.cloud.dialogflow.v2.SessionsSettings;
import com.google.cloud.dialogflow.v2.TextInput;
import com.google.protobuf.Struct;
import com.google.protobuf.Value;
import com.lumi.assistant.config.DialogflowProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Real Dialogflow ES client backed by the Google Cloud Dialogflow v2 SDK.
 *
 * <p>Credentials come from {@code lumi.dialogflow.credentials-path} (a
 * service-account JSON file on the server) or, when that is blank, from
 * Application Default Credentials. Nothing is hard-coded and no secret is
 * logged. When no project id is configured the client reports
 * {@link #isConfigured()} = false and every call throws
 * {@link DialogflowNotConfiguredException} — it never returns a simulated
 * response.</p>
 */
@Component
public class GoogleDialogflowClient implements DialogflowClient {

    private static final Logger log = LoggerFactory.getLogger(GoogleDialogflowClient.class);

    private final DialogflowProperties properties;

    public GoogleDialogflowClient(DialogflowProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Override
    public DialogflowResult detectIntent(String sessionId, String text) {
        if (!properties.isConfigured()) {
            throw new DialogflowNotConfiguredException(
                    "Dialogflow is not configured: DIALOGFLOW_PROJECT_ID is not set.");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId is required");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text is required");
        }

        try (SessionsClient client = buildClient()) {
            SessionName session = SessionName.of(properties.getProjectId(), sessionId);
            QueryInput queryInput = QueryInput.newBuilder()
                    .setText(TextInput.newBuilder()
                            .setText(text)
                            .setLanguageCode(properties.getLanguageCode())
                            .build())
                    .build();
            DetectIntentRequest request = DetectIntentRequest.newBuilder()
                    .setSession(session.toString())
                    .setQueryInput(queryInput)
                    .build();
            DetectIntentResponse response = client.detectIntent(request);
            return toResult(response.getQueryResult());
        } catch (IOException ex) {
            throw new DialogflowCallException("Could not initialise the Dialogflow client", ex);
        } catch (RuntimeException ex) {
            if (ex instanceof DialogflowNotConfiguredException
                    || ex instanceof IllegalArgumentException) {
                throw ex;
            }
            throw new DialogflowCallException("Dialogflow detectIntent call failed", ex);
        }
    }

    private SessionsClient buildClient() throws IOException {
        SessionsSettings.Builder builder = SessionsSettings.newBuilder();
        String path = properties.getCredentialsPath();
        if (path != null && !path.isBlank()) {
            try (InputStream in = new FileInputStream(path)) {
                GoogleCredentials credentials = GoogleCredentials.fromStream(in);
                builder.setCredentialsProvider(FixedCredentialsProvider.create(credentials));
            }
        }
        return SessionsClient.create(builder.build());
    }

    private static DialogflowResult toResult(QueryResult qr) {
        String intentName = qr.hasIntent() ? qr.getIntent().getDisplayName() : null;
        double confidence = qr.getIntentDetectionConfidence();
        String fulfillmentText = qr.getFulfillmentText();
        boolean fallback = qr.getIntent().getIsFallback();
        String action = qr.getAction();
        Map<String, String> params = new LinkedHashMap<>();
        Struct struct = qr.getParameters();
        if (struct != null) {
            for (Map.Entry<String, Value> e : struct.getFieldsMap().entrySet()) {
                Value v = e.getValue();
                if (v != null && v.hasStringValue()) {
                    params.put(e.getKey(), v.getStringValue());
                } else if (v != null && v.hasNumberValue()) {
                    params.put(e.getKey(), String.valueOf(v.getNumberValue()));
                } else if (v != null && v.hasBoolValue()) {
                    params.put(e.getKey(), String.valueOf(v.getBoolValue()));
                }
            }
        }
        return new DialogflowResult(intentName, confidence, fulfillmentText,
                fallback, action, params);
    }
}
