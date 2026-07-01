package backend.external.gocamping;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gocamping.api")
public record GoCampingProperties(String serviceKey, String baseUrl) {}
