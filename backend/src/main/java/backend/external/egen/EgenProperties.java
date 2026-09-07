package backend.external.egen;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "egen.api")
public record EgenProperties(String serviceKey, String baseUrl) {}
