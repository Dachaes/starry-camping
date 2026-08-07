package com.starrycamping.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.starrycamping.app.data.model.*
import com.starrycamping.app.data.repository.AstronomyRepository
import com.starrycamping.app.domain.AstronomyCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AstronomyUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val observerLocation: ObserverLocation = ObserverLocation(37.5665, 126.9780),
    val locationName: String = "서울",
    val selectedInstant: Instant = Instant.now(),
    val isNow: Boolean = true,
    val stars: List<StarAltAz> = emptyList(),
    val constellationLines: List<ConstellationLineAltAz> = emptyList(),
    val visibleConstellations: List<ConstellationVisibility> = emptyList(),
    val selectedConstellationCode: String? = null,
    val isOfflineCache: Boolean = false
) {
    val selectedConstellation: ConstellationVisibility?
        get() = visibleConstellations.find { it.code == selectedConstellationCode }

    val displayTime: String
        get() {
            val ldt = selectedInstant.atZone(ZoneId.of("Asia/Seoul")).toLocalDateTime()
            return DateTimeFormatter.ofPattern("M월 d일 HH:mm").format(ldt)
        }
}

class AstronomyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AstronomyRepository.getInstance(application)

    private val _state = MutableStateFlow(AstronomyUiState())
    val state: StateFlow<AstronomyUiState> = _state.asStateFlow()

    private var catalogStars: List<com.starrycamping.app.data.local.LocalStarEntity> = emptyList()
    private var catalogConstellations: List<com.starrycamping.app.data.local.LocalConstellationEntity> = emptyList()
    private var catalogLinePoints: List<com.starrycamping.app.data.local.LocalConstellationLinePointEntity> = emptyList()
    private var catalogLoaded = false

    fun initLocation(lat: Double, lng: Double, name: String) {
        val prev = _state.value
        val locationChanged = prev.observerLocation.latitude != lat || prev.observerLocation.longitude != lng
        _state.value = prev.copy(
            observerLocation = ObserverLocation(lat, lng),
            locationName = name,
            selectedInstant = if (prev.isNow) Instant.now() else prev.selectedInstant
        )
        if (!catalogLoaded) {
            catalogLoaded = true
            viewModelScope.launch { loadCatalog() }
        } else if (locationChanged && catalogStars.isNotEmpty()) {
            recalculate()
        }
    }

    fun movePreviousHour() {
        val newTime = _state.value.selectedInstant.minusSeconds(3600)
        _state.value = _state.value.copy(selectedInstant = newTime, isNow = false)
        if (catalogStars.isNotEmpty()) recalculate()
    }

    fun moveNextHour() {
        val newTime = _state.value.selectedInstant.plusSeconds(3600)
        _state.value = _state.value.copy(selectedInstant = newTime, isNow = false)
        if (catalogStars.isNotEmpty()) recalculate()
    }

    fun moveToNow() {
        _state.value = _state.value.copy(selectedInstant = Instant.now(), isNow = true)
        if (catalogStars.isNotEmpty()) recalculate()
    }

    fun selectConstellation(code: String?) {
        _state.value = _state.value.copy(selectedConstellationCode = code)
    }

    private suspend fun loadCatalog() {
        // 1. Room 캐시 먼저 표시
        val cached = repository.loadFromCache()
        if (cached != null) {
            catalogStars = cached.stars
            catalogConstellations = cached.constellations
            catalogLinePoints = cached.linePoints
            recalculate()
        }

        // 2. 오래됐으면 서버에서 갱신
        if (repository.isCacheStale()) {
            val result = repository.refreshFromServer()
            result.onSuccess { fresh ->
                catalogStars = fresh.stars
                catalogConstellations = fresh.constellations
                catalogLinePoints = fresh.linePoints
                recalculate()
                _state.value = _state.value.copy(isOfflineCache = false)
            }.onFailure {
                if (cached == null) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "별자리 데이터를 불러올 수 없습니다.\n인터넷 연결을 확인해 주세요."
                    )
                } else {
                    _state.value = _state.value.copy(isOfflineCache = true)
                }
            }
        }
    }

    private fun recalculate() {
        val location = _state.value.observerLocation
        val instant = if (_state.value.isNow) Instant.now() else _state.value.selectedInstant

        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                AstronomyCalculator.calculateSkyMap(
                    stars = catalogStars,
                    constellations = catalogConstellations,
                    linePoints = catalogLinePoints,
                    observer = location,
                    instant = instant
                )
            }
            _state.value = _state.value.copy(
                isLoading = false,
                errorMessage = null,
                stars = result.stars,
                constellationLines = result.lines,
                visibleConstellations = result.visibleConstellations
            )
        }
    }
}
