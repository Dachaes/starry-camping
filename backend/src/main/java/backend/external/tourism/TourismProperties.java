package backend.external.tourism;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tourism.api")
public record TourismProperties(String serviceKey, String baseUrl) {}
