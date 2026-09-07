import { NextRequest, NextResponse } from "next/server";

export async function GET(request: NextRequest) {
  const { searchParams } = new URL(request.url);

  const latitude = searchParams.get("latitude");
  const longitude = searchParams.get("longitude");

  if (!latitude || !longitude) {
    return NextResponse.json({ message: "latitude와 longitude가 필요합니다." }, { status: 400 });
  }

  const response = await fetch(
    `https://dapi.kakao.com/v2/local/geo/coord2regioncode.json?x=${longitude}&y=${latitude}`,
    {
      headers: {
        Authorization: `KakaoAK ${process.env.KAKAO_REST_API_KEY}`,
      },
    },
  );

  if (!response.ok) {
    return NextResponse.json({ message: "카카오 API 요청 실패" }, { status: response.status });
  }

  const data = await response.json();

  const region = data.documents?.find((item: { region_type: string }) => item.region_type === "H");

  if (!region) {
    return NextResponse.json({ message: "행정구역 정보를 찾을 수 없습니다." }, { status: 404 });
  }

  return NextResponse.json({
    sido: region.region_1depth_name,
    sigungu: region.region_2depth_name,
    eupmyeondong: region.region_3depth_name,
  });
}
