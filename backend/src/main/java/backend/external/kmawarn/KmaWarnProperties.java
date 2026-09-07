package backend.external.kmawarn;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 기상청 기상특보·지진정보 조회서비스 (data.go.kr 1360000) */
@ConfigurationProperties(prefix = "kma-warn.api")
public record KmaWarnProperties(String serviceKey, String baseUrl) {}
