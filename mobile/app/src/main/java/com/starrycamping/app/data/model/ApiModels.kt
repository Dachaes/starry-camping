package com.starrycamping.app.data.model

data class ApiResponse<T>(
    val status: Int,
    val data: T?
)

data class CurrentWeather(
    val temperature: Double,
    val feelsLike: Double,
    val weatherCode: Int,
    val weatherDescription: String,
    val humidity: Int,
    val precipitation: Double?,
    val windSpeed: Double,
    val windDirection: String,
    val pm10: Double,
    val pm25: Double,
    val pm10Grade: String,
    val pm25Grade: String
)

data class HourlyWeather(
    val dateTime: String,
    val weatherCode: Int,
    val weatherDescription: String,
    val temperature: Double,
    val humidity: Int,
    val precipProbability: Int,
    val precipitation: Double?,
    val windSpeed: Double,
    val windDirection: String
)

data class LightPollution(
    val nx: Int,
    val ny: Int,
    val latitude: Double?,
    val longitude: Double?,
    val bortle: Int,
    val bortleDescription: String,
    val mpsas: Double?,
    val brightnessRatio: Double?
)

data class CampingListItem(
    val id: Long,
    val contentId: String,
    val name: String,
    val lineIntro: String?,
    val doNm: String?,
    val sigunguNm: String?,
    val addr1: String?,
    val mapX: Double?,
    val mapY: Double?,
    val indutyList: String?,
    val facilityDivNm: String?,
    val sbrsCl: String?,
    val animalCmgCl: String?,
    val resveCl: String?,
    val thumbnailUrl: String?
)

data class TodayMoon(
    val date: String,
    val weekday: String,
    val moonAge: Double,
    val illumination: Int,
    val phaseCode: String,
    val phaseName: String,
    val phaseEmoji: String,
    val moonrise: String?,
    val moontransit: String?,
    val moonset: String?,
    val sunrise: String?,
    val sunset: String?
)

data class NextFullMoon(
    val date: String?,
    val daysUntil: Int?
)

data class MoonDay(
    val date: String,
    val weekday: String,
    val moonAge: Double,
    val illumination: Int,
    val phaseEmoji: String,
    val phaseName: String
)

data class MoonCalendarResponse(
    val today: TodayMoon?,
    val nextFullMoon: NextFullMoon?,
    val calendar: List<MoonDay>?
)

data class CampingDetail(
    val id: Long,
    val name: String? = null,
    val lineIntro: String? = null,
    val intro: String? = null,
    val firstImageUrl: String? = null,
    val thumbnailUrl: String? = null,
    val addr1: String? = null,
    val mapX: Double? = null,
    val mapY: Double? = null,
    val doNm: String? = null,
    val sigunguNm: String? = null,
    val tel: String? = null,
    val sbrsCl: String? = null,
    val indutyList: String? = null,
    val facilityDivNm: String? = null,
    val resveCl: String? = null,
    val resveUrl: String? = null,
    val homepage: String? = null,
    val animalCmgCl: String? = null
)

data class WellnessItem(
    val contentId: String?,
    val title: String,
    val addr1: String?,
    val addr2: String?,
    val tel: String?,
    val mapX: Double?,
    val mapY: Double?,
    val distanceM: Int?,
    val firstImage: String?,
    val firstImage2: String?,
    val cat1: String?,
    val cat2: String?,
    val cat3: String?
)

data class StarRankItem(
    val rank: Int,
    val campingId: Long?,
    val name: String?,
    val doNm: String?,
    val sigunguNm: String?,
    val thumbnailUrl: String?,
    val totalScore: Double,
    val grade: String
)

data class StarFactor(
    val score: Int,
    val weight: Double,
    val detail: String
)

data class StarIndexResponse(
    val totalScore: Double,
    val grade: String,
    val weather: StarFactor,
    val humidity: StarFactor,
    val airQuality: StarFactor,
    val lightPollution: StarFactor,
    val cloudCover: StarFactor,
    val moonBrightness: StarFactor
)
