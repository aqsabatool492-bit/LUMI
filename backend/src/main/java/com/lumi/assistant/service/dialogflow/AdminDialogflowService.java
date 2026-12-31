package com.lumi.assistant.service.dialogflow;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.config.DialogflowProperties;
import com.lumi.assistant.dialogflow.DialogflowClient;
import com.lumi.assistant.dialogflow.DialogflowWebhookService;
import com.lumi.assistant.dto.dialogflow.DialogflowSettingsRequest;
import com.lumi.assistant.dto.dialogflow.DialogflowSettingsResponse;
import com.lumi.assistant.dto.dialogflow.DialogflowStatusResponse;
import com.lumi.assistant.dto.dialogflow.WebhookRequestDto;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import com.lumi.assistant.entity.DialogflowEntity;
import com.lumi.assistant.entity.DialogflowIntent;
import com.lumi.assistant.entity.DialogflowSettings;
import com.lumi.assistant.repository.DialogflowEntityRepository;
import com.lumi.assistant.repository.DialogflowIntentRepository;
import com.lumi.assistant.repository.DialogflowSettingsRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin Dialogflow management (A4).
 *
 * <p>Intents and entities are the LOCAL mirror rows in the database. Google
 * Dialogflow ES does not expose a supported API here for editing them, so this
 * service never claims a remote sync happened: rows keep their
 * {@code syncStatus} (LOCAL_ONLY unless a real sync set it).</p>
 *
 * <p>No credential contents or secret values are ever returned.</p>
 */
@Service
public class AdminDialogflowService {

    private static final String MODULE = "DIALOGFLOW_MANAGEMENT";

    private final DialogflowSettingsRepository settingsRepository;
    private final DialogflowIntentRepository intentRepository;
    private final DialogflowEntityRepository entityRepository;
    private final DialogflowProperties properties;
    private final DialogflowClient dialogflowClient;
    private final DialogflowWebhookService webhookService;
    private final AuditService auditService;

    public AdminDialogflowService(DialogflowSettingsRepository settingsRepository,
                                  DialogflowIntentRepository intentRepository,
                                  DialogflowEntityRepository entityRepository,
                                  DialogflowProperties properties,
                                  DialogflowClient dialogflowClient,
                                  DialogflowWebhookService webhookService,
                                  AuditService auditService) {
        this.settingsRepository = settingsRepository;
        this.intentRepository = intentRepository;
        this.entityRepository = entityRepository;
        this.properties = properties;
        this.dialogflowClient = dialogflowClient;
        this.webhookService = webhookService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public DialogflowStatusResponse status() {
        DialogflowSettings settings = settingsRepository.findFirstByOrderBySettingIdAsc().orElse(null);
        DialogflowStatusResponse r = new DialogflowStatusResponse();
        r.setConfigured(dialogflowClient.isConfigured());
        r.setProjectId(properties.getProjectId());
        r.setLanguageCode(properties.getLanguageCode());
        r.setConnectionStatus(settings == null ? "NOT_CONFIGURED" : settings.getConnectionStatus());
        r.setLastCheckedAt(settings == null ? null : settings.getLastCheckedAt());
        r.setWebhookEnabled(settings != null && Boolean.TRUE.equals(settings.getWebhookEnabled()));
        r.setWebhookUrl(settings == null ? null : settings.getWebhookUrl());
        r.setWebhookSecretConfigured(properties.getWebhookSecret() != null
                && !properties.getWebhookSecret().isBlank());
        r.setCredentialsPathConfigured(properties.getCredentialsPath() != null
                && !properties.getCredentialsPath().isBlank());
        r.setIntentCount(intentRepository.count());
        r.setEntityCount(entityRepository.count());
        r.setLocalOnlyIntents(intentRepository.countBySyncStatus("LOCAL_ONLY"));
        r.setLocalOnlyEntities(entityRepository.countBySyncStatus("LOCAL_ONLY"));
        return r;
    }

    @Transactional(readOnly = true)
    public List<DialogflowIntent> listIntents() {
        return intentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<DialogflowEntity> listEntities() {
        return entityRepository.findAll();
    }

    @Transactional(readOnly = true)
    public DialogflowSettingsResponse getSettings() {
        DialogflowSettings settings = settingsRepository.findFirstByOrderBySettingIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("DialogflowSettings", "singleton"));
        return DialogflowSettingsResponse.from(settings);
    }

    @Transactional
    public DialogflowSettingsResponse updateSettings(DialogflowSettingsRequest req, AuditActor actor) {
        DialogflowSettings s = settingsRepository.findFirstByOrderBySettingIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("DialogflowSettings", "singleton"));
        if (req.getProjectId() != null) s.setProjectId(req.getProjectId().trim());
        if (req.getLanguageCode() != null) s.setLanguageCode(req.getLanguageCode().trim());
        if (req.getCredentialsPath() != null) s.setCredentialsPath(req.getCredentialsPath().trim());
        if (req.getWebhookEnabled() != null) s.setWebhookEnabled(req.getWebhookEnabled());
        if (req.getWebhookUrl() != null) s.setWebhookUrl(req.getWebhookUrl().trim());
        if (req.getFallbackMessage() != null) s.setFallbackMessage(req.getFallbackMessage());
        if (req.getEscalationEnabled() != null) s.setEscalationEnabled(req.getEscalationEnabled());
        if (req.getEscalationMessage() != null) s.setEscalationMessage(req.getEscalationMessage());
        if (req.getContextLifespan() != null) s.setContextLifespan(req.getContextLifespan());
        s.setUpdatedBy(actor == null ? null : actor.actorId());
        s.setUpdatedAt(LocalDateTime.now());
        DialogflowSettings saved = settingsRepository.save(s);
        auditService.success(actor, "DIALOGFLOW_SETTINGS_UPDATE", MODULE,
                "DialogflowSettings", saved.getSettingId(), "Updated Dialogflow settings");
        return DialogflowSettingsResponse.from(saved);
    }

    /**
     * Runs the local fulfillment handler with a synthetic request. This tests
     * the webhook handler logic only — it does NOT call Google.
     */
    public WebhookResponseDto testWebhook(String queryText) {
        WebhookRequestDto req = new WebhookRequestDto();
        req.setResponseId("admin-test-" + System.currentTimeMillis());
        WebhookRequestDto.QueryResult qr = new WebhookRequestDto.QueryResult();
        qr.setQueryText(queryText);
        qr.setAction("support");
        WebhookRequestDto.Intent intent = new WebhookRequestDto.Intent();
        intent.setDisplayName("admin.test");
        qr.setIntent(intent);
        req.setQueryResult(qr);
        return webhookService.handle(req);
    }
}
