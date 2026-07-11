package backend.external.wellness;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wellness.api")
public record WellnessProperties(String serviceKey, String baseUrl) {}
