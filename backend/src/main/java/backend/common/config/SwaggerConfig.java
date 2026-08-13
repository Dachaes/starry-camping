package backend.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("별 헤는 캠핑 API")
                .description("""
                    캠핑장 별보기 지수 서비스 백엔드 API 문서

                    **사용 외부 API**
                    - 기상청 단기예보 / 초단기예보
                    - 에어코리아 대기오염정보
                    - 한국천문연구원 월령 / 출몰시각
                    - 한국관광공사 고캠핑, 관광정보
                    - 응급의료기관 / 약국 / 대피소
                    """)
                .version("v1.0"));
    }
}
