package backend.external.tourism.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TourismItem {

    @JsonProperty("contentid")     private String contentId;
    @JsonProperty("contenttypeid") private String contentTypeId;
    @JsonProperty("title")         private String title;
    @JsonProperty("addr1")         private String addr1;
    @JsonProperty("addr2")         private String addr2;
    @JsonProperty("zipcode")       private String zipcode;
    @JsonProperty("tel")           private String tel;
    @JsonProperty("mapx")          private String mapX;
    @JsonProperty("mapy")          private String mapY;
    @JsonProperty("dist")          private String dist;
    @JsonProperty("firstimage")    private String firstImage;
    @JsonProperty("firstimage2")   private String firstImage2;
    @JsonProperty("cat1")          private String cat1;
    @JsonProperty("cat2")          private String cat2;
    @JsonProperty("cat3")          private String cat3;
}
