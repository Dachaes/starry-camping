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
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class StarIndexScreenState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val locationName: String = "경기도 가평군",
    val lat: Double = 37.8315,
    val lng: Double = 127.5103,
    val starIndex: StarIndexResponse? = null,
    val hourlyWeather: List<HourlyWeather> = emptyList(),
    val topRankings: List<StarRankItem> = emptyList(),
    val rankingImages: Map<Long, String> = emptyMap(),
    val updateTime: String = ""
)

class StarIndexViewModel : ViewModel() {
    private val api = NetworkModule.apiService

    private val _state = MutableStateFlow(StarIndexScreenState())
    val state: StateFlow<StarIndexScreenState> = _state.asStateFlow()

    init { loadData() }

    fun loadData(
        lat: Double = _state.value.lat,
        lng: Double = _state.value.lng,
        locationName: String = _state.value.locationName
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true, error = null,
                lat = lat, lng = lng, locationName = locationName
            )
            try {
                val indexDef = async { runCatching { api.getStarIndex(lat, lng) } }
                val hourlyDef = async { runCatching { api.getHourlyWeather(lat, lng, 3).data ?: emptyList() } }
                val topDef = async { runCatching { api.getStarIndexTop(5) } }

                val top = topDef.await().getOrElse { emptyList() }

                // 랭킹 캠핑장 이미지 병렬 로드 (firstImageUrl 우선, thumbnailUrl 차선)
                val imageJobs = top.mapNotNull { r ->
                    r.campingId?.let { id ->
                        id to async {
                            runCatching {
                                api.getCampingDetail(id).data?.let { d ->
                                    d.firstImageUrl?.takeIf { it.isNotBlank() }
                                        ?: d.thumbnailUrl?.takeIf { it.isNotBlank() }
                                }
                            }.getOrNull()
                        }
                    }
                }
                val rankingImages = imageJobs
                    .mapNotNull { (id, job) -> job.await()?.let { url -> id to url } }
                    .toMap()

                val time = LocalTime.now(ZoneId.of("Asia/Seoul"))
                    .format(DateTimeFormatter.ofPattern("HH:mm"))

                _state.value = _state.value.copy(
                    isLoading = false,
                    starIndex = indexDef.await().getOrNull(),
                    hourlyWeather = hourlyDef.await().getOrElse { emptyList() },
                    topRankings = top,
                    rankingImages = rankingImages,
                    updateTime = time
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "데이터를 불러올 수 없습니다."
                )
            }
        }
    }
}
