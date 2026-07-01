package backend.common.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "모든 API의 공통 응답 래퍼. 성공 시 success=true·data=결과·message=null, 실패 시 success=false·data=null·message=오류설명.")
public record ApiResponse<T>(

    @Schema(description = "요청 성공 여부. true=성공, false=실패", example = "true")
    boolean success,

    @Schema(description = "실제 응답 데이터. 성공 시에만 값이 있고, 실패 시 null")
    T data,

    @Schema(description = "오류 메시지. 성공 시 null, 실패 시 오류 원인 설명", example = "null")
    String message

) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, null, message);
    }
}
