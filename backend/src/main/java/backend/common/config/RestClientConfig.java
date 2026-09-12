package backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    /**
     * 요청마다 커넥션을 새로 여는 방식을 유지한다.
     *
     * 커넥션 풀(JdkClientHttpRequestFactory)로 바꿔봤지만, 기상청 격자를 수백 건 동시에 받는 동안
     * 같은 클라이언트를 공유하는 Open-Meteo 호출이 읽기 타임아웃으로 줄줄이 실패했다
     * (전국 워밍업 34건 중 23건 실패 → 되돌린 뒤 0건). 격자 수집 속도에는 차이가 없었다.
     */
    @Bean
    public RestClient restClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(15));
        return RestClient.builder().requestFactory(factory).build();
    }
}
