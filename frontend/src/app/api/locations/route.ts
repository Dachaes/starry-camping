import { NextRequest, NextResponse } from "next/server";

export async function GET(request: NextRequest) {
  const { searchParams } = new URL(request.url);

  const latitude = searchParams.get("latitude");
  const longitude = searchParams.get("longitude");

  if (!latitude || !longitude) {
    return NextResponse.json({ message: "latitude와 longitude가 필요합니다." }, { status: 400 });
  }

  const apiKey = process.env.KAKAO_REST_API_KEY?.trim();
  if (!apiKey) {
    return NextResponse.json(
      { message: "지역 조회 서버의 KAKAO_REST_API_KEY가 설정되지 않았습니다." },
      { status: 503 },
    );
  }

  let response: Response;
  try {
    response = await fetch(
      `https://dapi.kakao.com/v2/local/geo/coord2regioncode.json?x=${longitude}&y=${latitude}`,
      {
        headers: {
          Authorization: `KakaoAK ${apiKey}`,
        },
      },
    );
  } catch {
    return NextResponse.json(
      { message: "지역 조회 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." },
      { status: 502 },
    );
  }

  if (!response.ok) {
    const message =
      response.status === 401 || response.status === 403
        ? "카카오 지역 조회 인증에 실패했습니다. 서버의 REST API 키와 권한을 확인해 주세요."
        : "카카오 지역 조회 서비스 요청에 실패했습니다. 잠시 후 다시 시도해 주세요.";
    return NextResponse.json({ message }, { status: 502 });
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
