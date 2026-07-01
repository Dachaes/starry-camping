package backend.external.kma;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kma.api")
public record KmaProperties(String authKey, String baseUrl) {}
