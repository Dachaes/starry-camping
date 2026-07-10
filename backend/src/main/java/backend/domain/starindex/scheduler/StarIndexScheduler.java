package backend.domain.starindex.scheduler;

import backend.domain.starindex.service.StarIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class StarIndexScheduler {

    private final StarIndexService starIndexService;

    /** 서버 시작 시 백그라운드에서 즉시 캐시 워밍업 */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpOnStartup() {
        CompletableFuture.runAsync(() -> {
            log.info("[StarIndex] 서버 시작 캐시 워밍업 시작");
            try {
                starIndexService.prefetchCache();
            } catch (Exception e) {
                log.error("[StarIndex] 캐시 워밍업 실패: {}", e.getMessage());
            }
        });
    }

    /** 매 정각 캐시 갱신 (서버 시작 1시간 후부터) */
    @Scheduled(fixedRate = 3_600_000, initialDelay = 3_600_000)
    public void hourlyRefresh() {
        log.info("[StarIndex] 시간별 캐시 갱신 시작");
        try {
            starIndexService.prefetchCache();
        } catch (Exception e) {
            log.error("[StarIndex] 캐시 갱신 실패: {}", e.getMessage());
        }
    }
}
