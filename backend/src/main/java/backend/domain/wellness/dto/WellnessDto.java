package backend.domain.wellness.dto;

import backend.external.wellness.dto.WellnessItem;

public record WellnessDto(
    String contentId,
    String title,
    String addr1,
    String addr2,
    String tel,
    Double mapX,
    Double mapY,
    Integer distanceM,
    String firstImage,
    String firstImage2,
    String cat1,
    String cat2,
    String cat3
) {
    public static WellnessDto from(WellnessItem item) {
        return new WellnessDto(
            item.getContentId(),
            item.getTitle(),
            item.getAddr1(),
            item.getAddr2(),
            item.getTel(),
            parseDouble(item.getMapX()),
            parseDouble(item.getMapY()),
            parseInteger(item.getDist()),
            item.getFirstImage(),
            item.getFirstImage2(),
            item.getCat1(),
            item.getCat2(),
            item.getCat3()
        );
    }

    private static Double parseDouble(String v) {
        if (v == null || v.isBlank()) return null;
        try { return Double.parseDouble(v); } catch (NumberFormatException e) { return null; }
    }

    private static Integer parseInteger(String v) {
        if (v == null || v.isBlank()) return null;
        try { return (int) Double.parseDouble(v); } catch (NumberFormatException e) { return null; }
    }
}
