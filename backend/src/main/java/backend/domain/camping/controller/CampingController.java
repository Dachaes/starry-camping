package backend.domain.camping.controller;

import backend.common.response.ApiResponse;
import backend.domain.camping.dto.CampingDetailDto;
import backend.domain.camping.dto.CampingFilterItemDto;
import backend.domain.camping.dto.CampingListDto;
import backend.domain.camping.service.CampingFilterService;
import backend.domain.camping.service.CampingService;
import backend.domain.camping.service.CampingSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/campings")
@Tag(name = "캠핑장 API", description = "한국관광공사 고캠핑 정보 조회서비스 기반. 캠핑장 데이터는 PostgreSQL에 저장되며 /admin/sync로 갱신합니다.")
@RequiredArgsConstructor
public class CampingController {

    private final CampingService campingService;
    private final CampingSyncService campingSyncService;
    private final CampingFilterService campingFilterService;

    @GetMapping
    @Operation(
        summary = "캠핑장 목록 조회",
        description = "DB에 저장된 캠핑장 목록을 페이지네이션으로 반환합니다. doNm(도)·sigunguNm(시군구)으로 지역 필터가 가능합니다."
    )
    public ApiResponse<Page<CampingListDto>> list(
        @Parameter(description = "도 이름 필터 (예: 경기도, 강원도)") @RequestParam(required = false) String doNm,
        @Parameter(description = "시군구 이름 필터 (예: 가평군)") @RequestParam(required = false) String sigunguNm,
        @Parameter(description = "페이지 번호 (0부터 시작)", example = "0") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "페이지 크기", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(campingService.list(doNm, sigunguNm, page, size));
    }

    @GetMapping("/{id}")
    @Operation(
        summary = "캠핑장 상세 조회",
        description = "DB id로 캠핑장의 전체 정보와 이미지 목록을 반환합니다. 별보기 지수 화면(화면3)에서 사용합니다."
    )
    public ApiResponse<CampingDetailDto> detail(
        @Parameter(description = "DB 기본키 id", example = "8") @PathVariable Long id
    ) {
        return ApiResponse.ok(campingService.detail(id));
    }

    @GetMapping("/search")
    @Operation(
        summary = "캠핑장 키워드 검색",
        description = "캠핑장명, 주소1, 시군구 기준 키워드 검색입니다. 홈 화면·지도 화면의 검색창에서 사용합니다."
    )
    public ApiResponse<Page<CampingListDto>> search(
        @Parameter(description = "검색 키워드", example = "가평") @RequestParam String keyword,
        @Parameter(description = "페이지 번호") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(campingService.search(keyword, page, size));
    }

    @GetMapping("/nearby")
    @Operation(
        summary = "주변 캠핑장 조회 (위치 기반)",
        description = """
            위도/경도 기준 반경(km) 내 캠핑장을 거리 오름차순으로 반환합니다.

            **알고리즘:** 바운딩박스로 1차 DB 필터 → Haversine 공식으로 거리 계산 후 정렬 → 최대 size개 반환

            **활용:** 홈 화면 '현재 위치 주변 추천', 별보기 지수 화면의 주변 캠핑장 리스트
            """
    )
    public ApiResponse<List<CampingListDto>> nearby(
        @Parameter(description = "위도", example = "37.7734") @RequestParam double lat,
        @Parameter(description = "경도", example = "127.4102") @RequestParam double lng,
        @Parameter(description = "검색 반경 (km)", example = "30") @RequestParam(defaultValue = "30") double radiusKm,
        @Parameter(description = "최대 반환 수", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok(campingService.nearby(lat, lng, radiusKm, size));
    }

    @GetMapping("/filter")
    @Operation(
        summary = "캠핑장 조건 검색 (지도 화면)",
        description = """
            지역·거리·야영장 구분·부대시설·별보기 지수를 함께 거는 검색입니다.
            기존 목록/검색/주변 API는 그대로 두고 별도로 제공합니다.

            야영장 구분은 선택한 것 중 하나라도 맞으면(OR), 부대시설은 선택한 것을 모두 갖춰야(AND) 통과합니다.
            서로 다른 조건끼리는 AND입니다.

            지도 마커와 결과 카드가 같은 목록을 쓰기 때문에 페이지로 나누지 않고 한 번에 반환합니다. (최대 200건)
            """
    )
    public ApiResponse<CampingFilterService.Result> filter(
        @Parameter(
            description = "도. 아래 17개 중 하나. 서울특별시, 부산광역시, 대구광역시, 인천광역시, "
                + "광주광역시, 대전광역시, 울산광역시, 세종특별자치시, 경기도, 강원특별자치도, "
                + "충청북도, 충청남도, 전북특별자치도, 전라남도, 경상북도, 경상남도, 제주특별자치도. "
                + "구 명칭(강원도, 전라북도)은 동기화 시 위 이름으로 정규화되므로 조회되지 않습니다.",
            example = "강원특별자치도")
        @RequestParam(required = false) String doNm,

        @Parameter(description = "시군구", example = "홍천군")
        @RequestParam(required = false) String sigunguNm,

        @Parameter(description = "캠핑장명·주소 키워드")
        @RequestParam(required = false) String keyword,

        @Parameter(description = "기준 위도. 거리 필터·거리순 정렬에 필요", example = "37.7734")
        @RequestParam(required = false) Double lat,

        @Parameter(description = "기준 경도", example = "127.4102")
        @RequestParam(required = false) Double lng,

        @Parameter(description = "반경 km. lat·lng와 함께 줄 때만 적용", example = "100")
        @RequestParam(required = false) Double radiusKm,

        @Parameter(
            description = "야영장 구분 (OR). 일반야영장, 자동차야영장, 글램핑, 카라반, 캠프닉. "
                + "차박은 고캠핑 데이터에 없어 지원하지 않습니다.",
            example = "일반야영장")
        @RequestParam(required = false) List<String> induty,

        @Parameter(
            description = "부대시설 (AND). 전기, 온수, 무선인터넷, 장작판매, 물놀이장, 운동시설, "
                + "놀이터, 마트.편의점, 산책로, 트렘폴린, 운동장, 덤프스테이션. "
                + "장작판매는 띄어쓰기가 없습니다."
                + "기본 버튼은 전기, 온수, 무선인터넷, 장작판매 4종류",
            example = "전기")
        @RequestParam(required = false) List<String> sbrs,

        @Parameter(
            description = "별보기 지수 하한 (0~100). 다른 조건을 통과한 대상이 300건을 넘으면 "
                + "빛공해·달밝기 기준 상위 300건만 점수를 계산하고, 나머지는 starScore가 null이라 탈락합니다.",
            example = "60")
        @RequestParam(required = false) Double minStarScore,

        @Parameter(description = "정렬. STAR_SCORE(기본), DISTANCE(lat·lng 필요), NAME. "
            + "STAR_SCORE가 아니고 minStarScore도 없으면 별보기 지수를 계산하지 않아 starScore가 null입니다.")
        @RequestParam(required = false) CampingFilterService.SortBy sort,

        @Parameter(description = "최대 반환 수. 기본 100, 최대 200", example = "100")
        @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.ok(campingFilterService.search(new CampingFilterService.Request(
            doNm, sigunguNm, keyword, lat, lng, radiusKm, induty, sbrs, minStarScore, sort, size
        )));
    }

    @PostMapping("/admin/sync")
    @Operation(
        summary = "[관리자] 전체 캠핑장 동기화",
        description = """
            고캠핑 API에서 전체 캠핑장 데이터를 가져와 DB에 upsert합니다.

            **처리 흐름:** API 페이지네이션 수신 (1,000건/페이지) → DB 기존 데이터 비교 → saveAll() 배치 처리

            **소요 시간:** 약 4,500개 캠핑장 기준 수십 초 소요. 최초 1회 또는 데이터 갱신 시 실행하세요.
            """
    )
    public ApiResponse<String> syncAll() {
        int count = campingSyncService.syncAll();
        return ApiResponse.ok(count + "개 캠핑장 동기화 완료");
    }

    @PostMapping("/admin/sync-images/{contentId}")
    @Operation(
        summary = "[관리자] 특정 캠핑장 이미지 동기화",
        description = "contentId의 이미지를 고캠핑 imageList API에서 가져와 camping_image 테이블에 저장합니다."
    )
    public ApiResponse<String> syncImages(
        @Parameter(description = "고캠핑 API contentId") @PathVariable String contentId
    ) {
        int count = campingSyncService.syncImages(contentId);
        return ApiResponse.ok(contentId + " 이미지 " + count + "개 동기화 완료");
    }
}
