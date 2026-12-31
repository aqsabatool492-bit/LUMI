package com.lumi.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * In-app rate limiting settings, bound from {@code lumi.rate-limit.*}.
 *
 * <p>The limiter is in-memory and therefore instance-local: it does not
 * coordinate across multiple application instances. For production, also
 * apply rate limiting at the edge/proxy.</p>
 */
@Component
@ConfigurationProperties(prefix = "lumi.rate-limit")
public class RateLimitProperties {

    private boolean enabled = true;
    /** Requests allowed per window for /api/auth/** per client IP. */
    private int authRequestsPerWindow = 20;
    /** Requests allowed per window for the Dialogflow webhook per client IP. */
    private int webhookRequestsPerWindow = 120;
    /** Window length in seconds. */
    private long windowSeconds = 60;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getAuthRequestsPerWindow() { return authRequestsPerWindow; }
    public void setAuthRequestsPerWindow(int authRequestsPerWindow) {
        this.authRequestsPerWindow = Math.max(1, authRequestsPerWindow);
    }

    public int getWebhookRequestsPerWindow() { return webhookRequestsPerWindow; }
    public void setWebhookRequestsPerWindow(int webhookRequestsPerWindow) {
        this.webhookRequestsPerWindow = Math.max(1, webhookRequestsPerWindow);
    }

    public long getWindowSeconds() { return windowSeconds; }
    public void setWindowSeconds(long windowSeconds) {
        this.windowSeconds = Math.max(1, windowSeconds);
    }
}
