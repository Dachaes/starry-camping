package backend.external.kasi;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kasi.api")
public record KasiProperties(
    String serviceKey,
    String moonAgeUrl,
    String riseSetUrl
) {}
