import { apiRequest } from "@/api/client";

export type WeatherItem = {
  dateTime: string;
  weatherCode: number;
  weatherDescription: string;
  temperature: number;
  humidity: number;
  precipProbability: number;
  precipitation: number | null;
  windSpeed: number;
  windDirection: string;
};

type WeatherResponse = WeatherItem[];

type ApiResponse<T> = {
  success: boolean;
  data: T;
  message: string | null;
};

export async function getHourlyWeather(latitude: number, longitude: number, days = 1) {
  const result = await apiRequest<ApiResponse<WeatherResponse>>(
    "/api/v1/weather/hourly",
    undefined,
    {
      lat: latitude,
      lng: longitude,
      days,
    },
  );

  return result.data;
}
