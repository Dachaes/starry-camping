package com.starrycamping.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starrycamping.app.data.api.NetworkModule
import com.starrycamping.app.data.model.*
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class HomeState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val locationName: String = "경기도 가평군",
    val lat: Double = 37.8315,
    val lng: Double = 127.5103,
    val currentWeather: CurrentWeather? = null,
    val hourlyWeather: List<HourlyWeather> = emptyList(),
    val nearbyCampings: List<CampingListItem> = emptyList(),
    val campingImages: Map<Long, String> = emptyMap(),
    val wellnessItems: List<WellnessItem> = emptyList(),
    val moonCalendar: MoonCalendarResponse? = null,
    val starScore: Int = 0,
    val starGrade: String = "",
    val cloudPercent: Int = 0,
    val pm10Value: Double = 0.0,
    val moonIllumination: Int = 0,
    val bortleValue: Int = 5,
    val humidityValue: Int = 0,
    val updateTime: String = ""
)

class HomeViewModel : ViewModel() {
    private val api = NetworkModule.apiService

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        loadData()
    }

    fun loadData(
        lat: Double = _state.value.lat,
        lng: Double = _state.value.lng,
        locationName: String = _state.value.locationName
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null, lat = lat, lng = lng, locationName = locationName)

            try {
                val weatherDef = async { runCatching { api.getCurrentWeather(lat, lng).data } }
                val hourlyDef = async { runCatching { api.getHourlyWeather(lat, lng, 2).data ?: emptyList() } }
                val campingsDef = async { runCatching { api.getNearbyCampings(lat, lng, 30.0, 5).data ?: emptyList() } }
                val moonDef = async { runCatching { api.getMoonCalendar(lat, lng) } }
                val wellnessDef = async { runCatching { api.getWellness(lat, lng) } }
                val starIndexDef = async { runCatching { api.getStarIndex(lat, lng) } }

                val weather = weatherDef.await().getOrNull()
                val hourly = hourlyDef.await().getOrElse { emptyList() }
                val campings = campingsDef.await().getOrElse { emptyList() }
                val moon = moonDef.await().getOrNull()
                val wellness = wellnessDef.await().getOrElse { emptyList() }
                val starIndex = starIndexDef.await().getOrNull()

                val nowDt = LocalDateTime.now(ZoneId.of("Asia/Seoul"))
                val nowHour = nowDt.withMinute(0).withSecond(0).withNano(0)
                val now = LocalTime.now(ZoneId.of("Asia/Seoul"))

                val futureHourly = hourly.filter { h ->
                    val dt = parseDateTime(h.dateTime)
                    dt != null && !dt.isBefore(nowHour)
                }

                val starScore = starIndex?.totalScore?.let { Math.round(it).toInt() } ?: 0
                val starGrade = starIndex?.grade ?: ""
                val cloudPct = starIndex?.cloudCover?.let { 100 - it.score } ?: 0
                val humidity = starIndex?.humidity?.detail?.replace("%", "")?.trim()?.toIntOrNull() ?: 0
                val bortle = starIndex?.lightPollution?.detail?.removePrefix("Bortle ")?.trim()?.toIntOrNull() ?: 5

                val imageJobs = campings.map { c ->
                    c.id to async {
                        runCatching { api.getCampingDetail(c.id).data?.firstImageUrl }.getOrNull()
                    }
                }
                val campingImages = imageJobs
                    .mapNotNull { (id, job) -> job.await()?.let { url -> id to url } }
                    .filter { it.second.isNotBlank() }
                    .toMap()

                val time = now.format(DateTimeFormatter.ofPattern("HH:mm"))

                _state.value = _state.value.copy(
                    isLoading = false,
                    currentWeather = weather,
                    hourlyWeather = futureHourly,
                    nearbyCampings = campings,
                    campingImages = campingImages,
                    wellnessItems = wellness,
                    moonCalendar = moon,
                    starScore = starScore,
                    starGrade = starGrade,
                    cloudPercent = cloudPct,
                    pm10Value = weather?.pm10 ?: 0.0,
                    moonIllumination = moon?.today?.illumination ?: 0,
                    bortleValue = bortle,
                    humidityValue = humidity,
                    updateTime = time
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "데이터를 불러올 수 없습니다. 서버 연결을 확인해 주세요."
                )
            }
        }
    }

    private fun parseDateTime(dateTime: String): LocalDateTime? {
        val s = dateTime.take(19).replace(" ", "T")
        return try {
            LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        } catch (e1: Exception) {
            try {
                LocalDateTime.parse(s.take(16), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))
            } catch (e2: Exception) { null }
        }
    }
}
