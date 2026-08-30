package backend.external.forestfire;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 산림청 산불위험예보 (data.go.kr 1400377) */
@ConfigurationProperties(prefix = "forest-fire.api")
public record ForestFireProperties(String serviceKey, String baseUrl) {}
