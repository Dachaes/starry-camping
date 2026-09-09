package backend.external.gocamping.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** 고캠핑 imageList API 응답 항목 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CampingImageItem {
    private String contentId;
    private String serialnum;    // 이미지 일련번호
    private String imageUrl;
    private String thumbnailUrl;
    private String createdtime;
    private String modifiedtime;
}
