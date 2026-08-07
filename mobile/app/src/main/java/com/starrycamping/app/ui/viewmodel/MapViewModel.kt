package com.starrycamping.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starrycamping.app.data.api.NetworkModule
import com.starrycamping.app.data.model.CampingDetail
import com.starrycamping.app.data.model.CampingListItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapState(
    val starTopDetails: List<CampingDetail> = emptyList(),
    val starScores: Map<Long, Pair<Double, String>> = emptyMap(),
    val nearbyCampings: List<CampingListItem> = emptyList(),
    val nearbyImages: Map<Long, String> = emptyMap(),
    val selectedFilter: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val filteredMarkers: List<CampingDetail>
        get() = if (selectedFilter == null) starTopDetails
        else starTopDetails.filter { detail ->
            listOfNotNull(detail.indutyList, detail.facilityDivNm)
                .joinToString(" ")
                .contains(selectedFilter, ignoreCase = true)
        }

    val filteredNearbyCampings: List<CampingListItem>
        get() = if (selectedFilter == null) nearbyCampings
        else nearbyCampings.filter { camping ->
            listOfNotNull(camping.indutyList, camping.facilityDivNm)
                .joinToString(" ")
                .contains(selectedFilter, ignoreCase = true)
        }
}

class MapViewModel : ViewModel() {
    private val api = NetworkModule.apiService
    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()

    fun loadData(lat: Double, lng: Double) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            runCatching {
                // 별보기 지수 top 30 (전국) + 30km 이내 캠핑장 병렬 로드
                val topDef = async { runCatching { api.getStarIndexTop(30) }.getOrElse { emptyList() } }
                val nearbyDef = async {
                    runCatching { api.getNearbyCampings(lat, lng, 30.0, 30).data ?: emptyList() }
                        .getOrElse { emptyList() }
                }

                val top = topDef.await()
                val nearby = nearbyDef.await()

                // top 캠핑장 상세(좌표+이미지) 병렬 로드
                val starDetailJobs = top.mapNotNull { r ->
                    r.campingId?.let { id ->
                        async { runCatching { api.getCampingDetail(id).data }.getOrNull() }
                    }
                }
                val starTopDetails = starDetailJobs.awaitAll().filterNotNull()
                    .filter { it.mapX != null && it.mapY != null }

                val starScores = top
                    .mapNotNull { r -> r.campingId?.let { id -> id to (r.totalScore to r.grade) } }
                    .toMap()

                // 주변 캠핑장 이미지 병렬 로드
                val imageJobs = nearby.map { c ->
                    c.id to async {
                        runCatching {
                            api.getCampingDetail(c.id).data?.let { d ->
                                d.firstImageUrl?.takeIf { it.isNotBlank() }
                                    ?: d.thumbnailUrl?.takeIf { it.isNotBlank() }
                            }
                        }.getOrNull()
                    }
                }
                val nearbyImages = imageJobs
                    .mapNotNull { (id, job) -> job.await()?.let { id to it } }
                    .toMap()

                _state.value = _state.value.copy(
                    isLoading = false,
                    starScores = starScores,
                    starTopDetails = starTopDetails,
                    nearbyCampings = nearby,
                    nearbyImages = nearbyImages
                )
            }.onFailure { e ->
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun setFilter(type: String?) {
        _state.value = _state.value.copy(selectedFilter = type)
    }
}
