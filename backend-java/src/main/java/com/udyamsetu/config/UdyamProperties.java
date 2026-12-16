package com.udyamsetu.config;

import jakarta.annotation.PostConstruct;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties(prefix = "udyam")
public class UdyamProperties {

    private static final Pattern MODEL_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,100}");
    private static final Set<String> VALID_THINKING_LEVELS = Set.of("low", "medium", "high");

    private String appName = "Udyam Setu Backend";
    private String appVersion = "0.1.0";
    private String environment = "development";
    private String secretKey = "";
    private int accessTokenExpireMinutes = 10;
    private List<String> corsOrigins = new ArrayList<>();
    private List<String> allowedHosts = new ArrayList<>();
    private List<String> supportAdminEmails = new ArrayList<>();
    private String loggingLevel = "INFO";
    private String geminiApiKey = "";
    private String geminiModel = "gemini-3.5-flash-lite";
    private double geminiTimeoutSeconds = 60.0;
    private String geminiThinkingLevel = "low";
    private int authLoginRequestsPerMinute = 10;
    private int assistantRequestsPerMinute = 10;
    private int assistantMaxOutputTokens = 2048;
    private boolean cookieSecure = true;
    private boolean seedOnStartup = true;
    private boolean demoUserSeedOnStartup = false;
    private boolean serveFrontend = false;
    private String frontendRoot = "..";

    @PostConstruct
    public void validate() {
        environment = environment == null ? "development" : environment.trim().toLowerCase(Locale.ROOT);
        loggingLevel = loggingLevel == null ? "INFO" : loggingLevel.trim().toUpperCase(Locale.ROOT);
        geminiModel = geminiModel == null ? "" : geminiModel.trim();
        if (!MODEL_PATTERN.matcher(geminiModel).matches()) {
            throw new IllegalStateException("GEMINI_MODEL must be a valid model identifier");
        }
        geminiThinkingLevel = geminiThinkingLevel == null ? "low" : geminiThinkingLevel.trim().toLowerCase(Locale.ROOT);
        if (!VALID_THINKING_LEVELS.contains(geminiThinkingLevel)) {
            throw new IllegalStateException("GEMINI_THINKING_LEVEL must be low, medium, or high");
        }
        corsOrigins = normalizeList(corsOrigins, false);
        allowedHosts = normalizeList(allowedHosts, true);
        supportAdminEmails = normalizeList(supportAdminEmails, true);

        if ("production".equals(environment)) {
            validateProduction();
        }
    }

    private void validateProduction() {
        if (secretKey == null || secretKey.getBytes(StandardCharsets.UTF_8).length < 32
                || secretKey.toLowerCase(Locale.ROOT).startsWith("replace-with-")) {
            throw new IllegalStateException("Production requires a non-placeholder SECRET_KEY of at least 32 bytes");
        }
        if (corsOrigins.isEmpty()) {
            throw new IllegalStateException("Production requires at least one exact HTTPS CORS_ORIGINS value");
        }
        if (allowedHosts.isEmpty()) {
            throw new IllegalStateException("Production requires explicit ALLOWED_HOSTS values");
        }
        for (String host : allowedHosts) {
            if ("*".equals(host) || host.contains("/") || host.contains(":")) {
                throw new IllegalStateException("ALLOWED_HOSTS must contain exact hostnames without ports or wildcards");
            }
        }
        Set<String> hostSet = Set.copyOf(allowedHosts);
        for (String origin : corsOrigins) {
            URI uri = URI.create(origin);
            String exact = uri.getScheme() + "://" + uri.getAuthority();
            if ("*".equals(origin)
                    || !"https".equalsIgnoreCase(uri.getScheme())
                    || !StringUtils.hasText(uri.getHost())
                    || StringUtils.hasText(uri.getUserInfo())
                    || StringUtils.hasText(uri.getPath())
                    || uri.getQuery() != null
                    || uri.getFragment() != null
                    || !origin.equals(exact)) {
                throw new IllegalStateException("Production CORS_ORIGINS must be exact HTTPS origins without paths or wildcards");
            }
            if (!hostSet.contains(uri.getHost().toLowerCase(Locale.ROOT))) {
                throw new IllegalStateException("Every production CORS origin hostname must appear in ALLOWED_HOSTS");
            }
        }
    }

    private List<String> normalizeList(List<String> input, boolean lowercase) {
        if (input == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String item : input) {
            if (item == null) {
                continue;
            }
            for (String part : item.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    out.add(lowercase ? trimmed.toLowerCase(Locale.ROOT) : trimmed);
                }
            }
        }
        return List.copyOf(out);
    }

    public boolean isProduction() {
        return "production".equals(environment);
    }

    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }
    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }
    public String getSecretKey() { return secretKey; }
    public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
    public int getAccessTokenExpireMinutes() { return accessTokenExpireMinutes; }
    public void setAccessTokenExpireMinutes(int accessTokenExpireMinutes) { this.accessTokenExpireMinutes = accessTokenExpireMinutes; }
    public List<String> getCorsOrigins() { return corsOrigins; }
    public void setCorsOrigins(List<String> corsOrigins) { this.corsOrigins = corsOrigins; }
    public List<String> getAllowedHosts() { return allowedHosts; }
    public void setAllowedHosts(List<String> allowedHosts) { this.allowedHosts = allowedHosts; }
    public List<String> getSupportAdminEmails() { return supportAdminEmails; }
    public void setSupportAdminEmails(List<String> supportAdminEmails) { this.supportAdminEmails = supportAdminEmails; }
    public String getLoggingLevel() { return loggingLevel; }
    public void setLoggingLevel(String loggingLevel) { this.loggingLevel = loggingLevel; }
    public String getGeminiApiKey() { return geminiApiKey; }
    public void setGeminiApiKey(String geminiApiKey) { this.geminiApiKey = geminiApiKey; }
    public String getGeminiModel() { return geminiModel; }
    public void setGeminiModel(String geminiModel) { this.geminiModel = geminiModel; }
    public double getGeminiTimeoutSeconds() { return geminiTimeoutSeconds; }
    public void setGeminiTimeoutSeconds(double geminiTimeoutSeconds) { this.geminiTimeoutSeconds = geminiTimeoutSeconds; }
    public String getGeminiThinkingLevel() { return geminiThinkingLevel; }
    public void setGeminiThinkingLevel(String geminiThinkingLevel) { this.geminiThinkingLevel = geminiThinkingLevel; }
    public int getAuthLoginRequestsPerMinute() { return authLoginRequestsPerMinute; }
    public void setAuthLoginRequestsPerMinute(int authLoginRequestsPerMinute) { this.authLoginRequestsPerMinute = authLoginRequestsPerMinute; }
    public int getAssistantRequestsPerMinute() { return assistantRequestsPerMinute; }
    public void setAssistantRequestsPerMinute(int assistantRequestsPerMinute) { this.assistantRequestsPerMinute = assistantRequestsPerMinute; }
    public int getAssistantMaxOutputTokens() { return assistantMaxOutputTokens; }
    public void setAssistantMaxOutputTokens(int assistantMaxOutputTokens) { this.assistantMaxOutputTokens = assistantMaxOutputTokens; }
    public boolean isCookieSecure() { return cookieSecure; }
    public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
    public boolean isSeedOnStartup() { return seedOnStartup; }
    public void setSeedOnStartup(boolean seedOnStartup) { this.seedOnStartup = seedOnStartup; }
    public boolean isDemoUserSeedOnStartup() { return demoUserSeedOnStartup; }
    public void setDemoUserSeedOnStartup(boolean demoUserSeedOnStartup) { this.demoUserSeedOnStartup = demoUserSeedOnStartup; }
    public boolean isServeFrontend() { return serveFrontend; }
    public void setServeFrontend(boolean serveFrontend) { this.serveFrontend = serveFrontend; }
    public String getFrontendRoot() { return frontendRoot; }
    public void setFrontendRoot(String frontendRoot) { this.frontendRoot = frontendRoot; }
}
