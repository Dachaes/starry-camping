package com.starrycamping.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.starrycamping.app.data.api.NetworkModule
import com.starrycamping.app.data.model.*
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CampingDetailState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val camping: CampingDetail? = null,
    val currentWeather: CurrentWeather? = null,
    val lightPollution: LightPollution? = null,
    val moonCalendar: MoonCalendarResponse? = null,
    val wellnessItems: List<WellnessItem> = emptyList(),
    val starScore: Int = 0,
    val starGrade: String = ""
)

class CampingDetailViewModel(private val campingId: Long) : ViewModel() {
    private val api = NetworkModule.apiService

    private val _state = MutableStateFlow(CampingDetailState())
    val state: StateFlow<CampingDetailState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val camping = api.getCampingDetail(campingId).data
                    ?: throw Exception("캠핑장 정보를 찾을 수 없습니다")

                val lat = camping.mapY
                val lng = camping.mapX

                if (lat != null && lng != null) {
                    val starIndexDef = async { runCatching { api.getStarIndex(lat, lng) } }
                    val weatherDef   = async { runCatching { api.getCurrentWeather(lat, lng).data } }
                    val pollutionDef = async { runCatching { api.getLightPollution(lat, lng).data } }
                    val moonDef      = async { runCatching { api.getMoonCalendar(lat, lng) } }
                    val wellnessDef  = async { runCatching { api.getWellness(lat, lng, 15000, 4) } }

                    val starIndex = starIndexDef.await().getOrNull()

                    _state.value = CampingDetailState(
                        isLoading = false,
                        camping = camping,
                        currentWeather = weatherDef.await().getOrNull(),
                        lightPollution = pollutionDef.await().getOrNull(),
                        moonCalendar = moonDef.await().getOrNull(),
                        wellnessItems = wellnessDef.await().getOrElse { emptyList() },
                        starScore = starIndex?.totalScore?.let { Math.round(it).toInt() } ?: 0,
                        starGrade = starIndex?.grade ?: ""
                    )
                } else {
                    _state.value = CampingDetailState(isLoading = false, camping = camping)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "데이터를 불러올 수 없습니다"
                )
            }
        }
    }

    class Factory(private val campingId: Long) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return CampingDetailViewModel(campingId) as T
        }
    }
}
