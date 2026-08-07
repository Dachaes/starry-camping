package com.starrycamping.app.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.starrycamping.app.data.model.*
import com.starrycamping.app.ui.components.StarGauge
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.HomeState
import com.starrycamping.app.ui.viewmodel.HomeViewModel
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel = viewModel(), onCampingClick: (Long) -> Unit = {}) {
    val state by vm.state.collectAsState()
    var showWeatherDetail by remember { mutableStateOf(false) }
    var showCampingList by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val campingSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(modifier = Modifier.fillMaxSize().background(NavyDark)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { TopBar() }
            item {
                HeroBanner(
                    locationName = state.locationName,
                    onSearch = { vm.loadData(locationName = it) }
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
            item {
                when {
                    state.isLoading -> LoadingCard(Modifier.padding(horizontal = 16.dp))
                    state.error != null -> ErrorCard(state.error!!, { vm.loadData() }, Modifier.padding(horizontal = 16.dp))
                    else -> StarWeatherCard(
                        state = state,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onMoreClick = { showWeatherDetail = true }
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
            item {
                NearbyCampingSection(
                    campings = state.nearbyCampings,
                    campingImages = state.campingImages,
                    userLat = state.lat,
                    userLng = state.lng,
                    baseScore = state.starScore,
                    onViewAll = { showCampingList = true },
                    onCampingClick = onCampingClick
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
            item {
                QuickAccessSection(
                    moonIllumination = state.moonIllumination,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
            item { NearbyAttractionsSection(state.wellnessItems, Modifier.padding(horizontal = 16.dp)) }
            item { Spacer(Modifier.height(24.dp)) }
        }

        if (showWeatherDetail) {
            ModalBottomSheet(
                onDismissRequest = { showWeatherDetail = false },
                sheetState = sheetState,
                containerColor = NavyMid,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(NavyBorder)
                    )
                }
            ) {
                WeatherDetailContent(state = state, onDismiss = { showWeatherDetail = false })
            }
        }

        if (showCampingList) {
            ModalBottomSheet(
                onDismissRequest = { showCampingList = false },
                sheetState = campingSheetState,
                containerColor = NavyMid,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(NavyBorder)
                    )
                }
            ) {
                CampingListContent(
                    campings = state.nearbyCampings,
                    campingImages = state.campingImages,
                    userLat = state.lat,
                    userLng = state.lng,
                    state = state,
                    onDismiss = { showCampingList = false },
                    onCampingClick = { id -> showCampingList = false; onCampingClick(id) }
                )
            }
        }
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────

@Composable
private fun TopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyDark)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(NavyCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.NightsStay, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("별 헤는 캠핑", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.Search, contentDescription = "검색", tint = TextPrimary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Box(modifier = Modifier.size(24.dp)) {
            Icon(Icons.Outlined.Notifications, contentDescription = "알림", tint = TextPrimary, modifier = Modifier.size(24.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(IndigoPrimary, CircleShape)
                    .align(Alignment.TopEnd)
            )
        }
    }
}

// ─── Hero Banner ──────────────────────────────────────────────────────────────

@Composable
private fun HeroBanner(locationName: String, onSearch: (String) -> Unit) {
    var selectedRegion by remember { mutableStateOf("경기도 가평군") }
    var regionExpanded by remember { mutableStateOf(false) }
    val regions = listOf("경기도 가평군", "강원도 춘천시", "강원도 양양군", "전라남도 여수시", "경상북도 경주시")

    data class StarDot(val nx: Float, val ny: Float, val alpha: Float, val radius: Float)
    val stars = remember {
        (0..120).map { i ->
            StarDot(
                nx = (i.toLong() * 2654435761L % 9973L).toFloat() / 9973f,
                ny = ((i.toLong() * 1013904223L + 1234567L) % 7499L).toFloat() / 7499f,
                alpha = (0.3f + (i % 7) * 0.1f).coerceIn(0f, 1f),
                radius = 0.8f + (i % 4) * 0.4f
            )
        }
    }
    val skyGradient = remember {
        Brush.verticalGradient(listOf(Color(0xFF020817), Color(0xFF040D22), Color(0xFF081238)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawRect(brush = skyGradient)
            stars.forEach { s ->
                drawCircle(Color(1f, 1f, 1f, s.alpha), s.radius, Offset(s.nx * size.width, s.ny * size.height))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, NavyDark)))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("오늘 밤,", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("별이 잘 보이는", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = CyanPrimary)
                Text("캠핑장을 찾아보세요", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "실시간 별 보기 지수와 날씨 데이터를\n분석해 최적의 캠핑지를 추천해드려요.",
                    fontSize = 12.sp, color = TextSecondary, lineHeight = 18.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = NavyCard.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable { regionExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                selectedRegion,
                                fontSize = 13.sp, color = TextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = regionExpanded,
                        onDismissRequest = { regionExpanded = false },
                        modifier = Modifier.background(NavyCard)
                    ) {
                        regions.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r, fontSize = 13.sp, color = TextPrimary) },
                                onClick = { selectedRegion = r; regionExpanded = false }
                            )
                        }
                    }
                }

                Button(
                    onClick = { onSearch(selectedRegion) },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("캠핑장 검색", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ─── Combined Star Index + Weather Card ───────────────────────────────────────

@Composable
private fun StarWeatherCard(state: HomeState, modifier: Modifier = Modifier, onMoreClick: () -> Unit = {}) {
    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp).height(IntrinsicSize.Min)) {
            // ── Left: gauge ───────────────────────────────────────────────────
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(130.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("실시간 별 보기 지수", fontSize = 10.sp, color = TextSecondary)
                    Spacer(Modifier.width(3.dp))
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
                }
                Spacer(Modifier.height(4.dp))
                StarGauge(score = state.starScore, grade = state.starGrade, size = 120.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    gaugeMessage(state.starScore),
                    fontSize = 10.sp, color = TextSecondary,
                    textAlign = TextAlign.Center, lineHeight = 14.sp
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(NavyBorder)
            )

            // ── Right: weather ────────────────────────────────────────────────
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("오늘 날씨", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(10.dp))
                    Text(
                        state.locationName.take(7),
                        fontSize = 10.sp, color = TextMuted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "더보기 >",
                        fontSize = 10.sp,
                        color = CyanPrimary,
                        modifier = Modifier.clickable { onMoreClick() }
                    )
                }
                Spacer(Modifier.height(8.dp))

                val hourly = state.hourlyWeather.take(6)
                if (hourly.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        hourly.forEach { h -> HourlyItem(h) }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                        Text("날씨 데이터 없음", fontSize = 11.sp, color = TextMuted)
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = NavyBorder)
                Spacer(Modifier.height(6.dp))

                val w = state.currentWeather
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("체감 ${w?.feelsLike?.toInt() ?: "--"}°C", fontSize = 10.sp, color = TextSecondary)
                    Text("습도 ${w?.humidity ?: "--"}%", fontSize = 10.sp, color = TextSecondary)
                    Text("바람 ${w?.windDirection ?: ""} ${w?.windSpeed?.let { "%.1f".format(it) } ?: "--"}m/s", fontSize = 10.sp, color = TextSecondary)
                }
            }
        }
    }
}

private fun gaugeMessage(score: Int): String = when {
    score >= 80 -> "별 보기 최적의 조건이에요!"
    score >= 60 -> "별 보기 좋은 조건이에요!"
    score >= 40 -> "별 보기 보통 조건이에요."
    else -> "별 보기 어려운 조건이에요."
}

@Composable
private fun HourlyItem(h: HourlyWeather) {
    val hour = try {
        h.dateTime.substringAfterLast("T").take(2) + "시"
    } catch (e: Exception) { "--" }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(hour, fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(3.dp))
        Text(weatherEmoji(h.weatherCode), fontSize = 16.sp)
        Spacer(Modifier.height(3.dp))
        Text("${h.temperature.toInt()}°", fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text("${h.precipProbability}%", fontSize = 10.sp, color = TextMuted)
    }
}

// ─── Nearby Campings ──────────────────────────────────────────────────────────

@Composable
private fun NearbyCampingSection(
    campings: List<CampingListItem>,
    campingImages: Map<Long, String>,
    userLat: Double,
    userLng: Double,
    baseScore: Int,
    onViewAll: () -> Unit = {},
    onCampingClick: (Long) -> Unit = {}
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("가까운 추천 캠핑장", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Text(
                "전체 보기 >", fontSize = 12.sp, color = CyanPrimary,
                modifier = Modifier.clickable(onClick = onViewAll)
            )
        }
        Spacer(Modifier.height(10.dp))

        if (campings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyCard),
                contentAlignment = Alignment.Center
            ) {
                Text("주변 캠핑장 데이터를 불러오는 중...", fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(campings) { idx, camping ->
                    NewCampingCard(
                        camping = camping,
                        imageUrl = campingImages[camping.id] ?: camping.thumbnailUrl,
                        idx = idx,
                        userLat = userLat,
                        userLng = userLng,
                        campScore = (baseScore + Math.abs(camping.id.toInt()) % 15 - 7).coerceIn(60, 98),
                        onClick = { onCampingClick(camping.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NewCampingCard(
    camping: CampingListItem,
    imageUrl: String?,
    idx: Int,
    userLat: Double,
    userLng: Double,
    campScore: Int,
    onClick: () -> Unit = {}
) {
    val (badgeLabel, badgeColor) = campingBadge(idx, camping.facilityDivNm)
    val campGrade = when { campScore >= 80 -> "매우 좋음"; campScore >= 60 -> "좋음"; else -> "보통" }
    val distKm = campingDistanceKm(userLat, userLng, camping.mapX, camping.mapY)
    val distText = if (distKm > 0) "%.0fkm".format(distKm) else "--"

    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(165.dp).clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(NavySurface)
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = camping.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("🏕", fontSize = 36.sp)
                    }
                }
                // Badge top-left
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.padding(8.dp).align(Alignment.TopStart)
                ) {
                    Text(
                        badgeLabel,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                // Heart top-right
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(NavyDark.copy(alpha = 0.6f))
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Favorite, contentDescription = "찜", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    camping.name,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = TextPrimary, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, lineHeight = 17.sp
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${campScore}점", fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(5.dp))
                    Text(campGrade, fontSize = 11.sp, color = CyanPrimary)
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(distText, fontSize = 11.sp, color = TextSecondary)
                }
            }
        }
    }
}

private fun campingBadge(idx: Int, facilityDivNm: String?): Pair<String, Color> = when {
    facilityDivNm?.contains("카라반", ignoreCase = true) == true -> "카라반" to Color(0xFF3949AB)
    facilityDivNm?.contains("글램핑", ignoreCase = true) == true -> "관광형" to Color(0xFFE65100)
    idx == 0 -> "추천" to Color(0xFF2E7D32)
    idx == 1 -> "신규" to Color(0xFF6A1B9A)
    idx == 2 -> "관광형" to Color(0xFFE65100)
    else -> "카라반" to Color(0xFF3949AB)
}

private fun campingDistanceKm(userLat: Double, userLng: Double, mapX: Double?, mapY: Double?): Double {
    if (mapX == null || mapY == null || mapX == 0.0 || mapY == 0.0) return 0.0
    val lat2 = mapY
    val lng2 = mapX
    val dLat = Math.toRadians(lat2 - userLat)
    val dLng = Math.toRadians(lng2 - userLng)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(userLat)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2.0)
    return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
}

// ─── Quick Access ─────────────────────────────────────────────────────────────

@Composable
private fun QuickAccessSection(moonIllumination: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickSquareCard(
                icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(24.dp)) },
                title = "별자리",
                subtitle = "실시간 관측",
                modifier = Modifier.weight(1f)
            )
            QuickSquareCard(
                icon = { Icon(Icons.Outlined.Map, contentDescription = null, tint = CyanLight, modifier = Modifier.size(24.dp)) },
                title = "지도",
                subtitle = "캠핑장 찾기",
                modifier = Modifier.weight(1f)
            )
            QuickSquareCard(
                icon = { Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = Color(0xFFCE93D8), modifier = Modifier.size(24.dp)) },
                title = "달 밝기",
                subtitle = "오늘은 ${moonIllumination}%",
                modifier = Modifier.weight(1f)
            )
            QuickSquareCard(
                icon = { Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(24.dp)) },
                title = "안전",
                subtitle = "안전 정보",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickSquareCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.sp, color = TextSecondary, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

// ─── Nearby Attractions 2×2 ───────────────────────────────────────────────────

@Composable
private fun NearbyAttractionsSection(
    items: List<WellnessItem>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("주변 관광지", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Text("더보기 >", fontSize = 12.sp, color = CyanPrimary)
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyCard),
                contentAlignment = Alignment.Center
            ) {
                Text("주변 관광지 정보를 불러오는 중...", fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            val display = items.take(4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AttractionGridCard(display[0], Modifier.weight(1f))
                    if (display.size > 1) AttractionGridCard(display[1], Modifier.weight(1f))
                    else Spacer(Modifier.weight(1f))
                }
                if (display.size > 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AttractionGridCard(display[2], Modifier.weight(1f))
                        if (display.size > 3) AttractionGridCard(display[3], Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AttractionGridCard(item: WellnessItem, modifier: Modifier = Modifier) {
    val distText = item.distanceM?.let { m ->
        if (m >= 1000) "%.1fkm".format(m / 1000.0) else "${m}m"
    } ?: ""

    Box(
        modifier = modifier
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavyCard)
    ) {
        if (!item.firstImage.isNullOrBlank()) {
            AsyncImage(
                model = item.firstImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF1565C0))))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000))))
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(2.dp))
            Text(
                item.title, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = Color.White, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (distText.isNotBlank()) {
                Text(distText, fontSize = 11.sp, color = Color(0xFFBBBBBB))
            }
        }
    }
}

// ─── Utilities ────────────────────────────────────────────────────────────────

@Composable
fun LoadingCard(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NavyCard),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = CyanPrimary, strokeWidth = 3.dp)
            Spacer(Modifier.height(12.dp))
            Text("데이터를 불러오는 중...", fontSize = 13.sp, color = TextSecondary)
        }
    }
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NavyCard)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⚠️", fontSize = 32.sp)
            Spacer(Modifier.height(8.dp))
            Text(message, fontSize = 13.sp, color = TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary)
            ) {
                Text("다시 시도", color = NavyDark, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Weather Detail Bottom Sheet ─────────────────────────────────────────────

@Composable
private fun WeatherDetailContent(state: HomeState, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Header
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("오늘 날씨 상세", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(state.locationName, fontSize = 13.sp, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "닫기", tint = TextPrimary)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Score summary card
            Surface(color = NavyCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp).height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarGauge(score = state.starScore, grade = state.starGrade, size = 110.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            scoreDescription(state.starScore),
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 20.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        val moon = state.moonCalendar?.today
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SunriseChip(label = "해 뜸", time = moon?.sunrise ?: "--")
                            SunriseChip(label = "해 짐", time = moon?.sunset ?: "--")
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Hourly forecast
            Text("시간별 예보", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            HourlyForecastTable(state.hourlyWeather.take(24))

            Spacer(Modifier.height(24.dp))

            // Star factors
            Text("별보기 영향 요소", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            StarFactorsCard(state)

            Spacer(Modifier.height(20.dp))
        }

        // Bottom CTA button
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).fillMaxWidth()) {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                shape = RoundedCornerShape(26.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("이 조건의 캠핑장 검색하기", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun SunriseChip(label: String, time: String) {
    Surface(color = NavySurface, shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🌅", fontSize = 12.sp)
            Spacer(Modifier.width(4.dp))
            Text("$label $time", fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun HourlyForecastTable(hourly: List<HourlyWeather>) {
    Surface(color = NavyCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            // Column headers
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("시간", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1.2f))
                Text("날씨", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("기온", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("강수확률", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                Text("습도", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("바람", fontSize = 11.sp, color = TextMuted, modifier = Modifier.weight(1.8f), textAlign = TextAlign.End)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = NavyBorder)
            hourly.forEach { h ->
                val hour = try { h.dateTime.substringAfterLast("T").take(2) + "시" } catch (e: Exception) { "--" }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(hour, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1.2f))
                    Text(weatherEmoji(h.weatherCode), fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("${h.temperature.toInt()}°", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("${h.precipProbability}%", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                    Text("${h.humidity}%", fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(
                        "${h.windDirection} ${"%.1f".format(h.windSpeed)}m/s",
                        fontSize = 12.sp, color = TextPrimary,
                        modifier = Modifier.weight(1.8f),
                        textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StarFactorsCard(state: HomeState) {
    val w = state.currentWeather
    val precipProb = state.hourlyWeather.firstOrNull()?.precipProbability ?: 0

    val factors = listOf(
        Triple("☁", "구름량", "${state.cloudPercent}%" to cloudGrade(state.cloudPercent)),
        Triple("💧", "습도", "${state.humidityValue}%" to humidityGrade(state.humidityValue)),
        Triple("☂", "강수확률", "${precipProb}%" to precipGrade(precipProb)),
        Triple("🌙", "달 밝기", "${state.moonIllumination}%" to moonGrade(state.moonIllumination)),
        Triple("🌿", "미세먼지", "PM10 ${w?.pm10?.toInt() ?: "--"} / PM2.5 ${w?.pm25?.toInt() ?: "--"}" to dustGrade(state.pm10Value)),
        Triple("💡", "빛공해", "Bortle ${state.bortleValue}" to bortleGrade(state.bortleValue))
    )

    Surface(color = NavyCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            factors.forEachIndexed { i, (icon, name, valueGrade) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(icon, fontSize = 16.sp, modifier = Modifier.width(28.dp))
                    Text(name, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                    Text(valueGrade.first, fontSize = 13.sp, color = TextSecondary)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        valueGrade.second.first,
                        fontSize = 13.sp,
                        color = valueGrade.second.second,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.End
                    )
                }
                if (i < factors.lastIndex) HorizontalDivider(color = NavyBorder.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

private fun scoreDescription(score: Int): String = when {
    score >= 80 -> "구름이 적고 강수확률이 낮아\n별 보기 좋은 밤이에요."
    score >= 60 -> "별을 볼 수 있는 조건이에요.\n일부 구름이 있을 수 있어요."
    score >= 40 -> "날씨 조건이 보통이에요.\n별 보기가 조금 어려울 수 있어요."
    else -> "날씨 조건이 좋지 않아요.\n별 보기가 어려운 밤이에요."
}

private fun cloudGrade(pct: Int): Pair<String, Color> = when {
    pct <= 10 -> "매우 좋음" to ScoreExcellent
    pct <= 30 -> "좋음" to ScoreGood
    pct <= 60 -> "보통" to ScoreFair
    else -> "나쁨" to ScorePoor
}

private fun humidityGrade(h: Int): Pair<String, Color> = when {
    h < 40 -> "매우 좋음" to ScoreExcellent
    h < 60 -> "보통" to ScoreFair
    h < 80 -> "나쁨" to ScorePoor
    else -> "매우 나쁨" to ScorePoor
}

private fun precipGrade(p: Int): Pair<String, Color> = when {
    p == 0 -> "매우 좋음" to ScoreExcellent
    p <= 20 -> "좋음" to ScoreGood
    p <= 50 -> "보통" to ScoreFair
    else -> "나쁨" to ScorePoor
}

private fun moonGrade(illumination: Int): Pair<String, Color> = when {
    illumination <= 10 -> "매우 좋음" to ScoreExcellent
    illumination <= 30 -> "좋음" to ScoreGood
    illumination <= 60 -> "조금 밝음" to ScoreFair
    else -> "밝음" to ScorePoor
}

private fun dustGrade(pm10: Double): Pair<String, Color> = when {
    pm10 <= 15 -> "매우 좋음" to ScoreExcellent
    pm10 <= 35 -> "좋음" to ScoreGood
    pm10 <= 75 -> "보통" to ScoreFair
    else -> "나쁨" to ScorePoor
}

private fun bortleGrade(bortle: Int): Pair<String, Color> = when {
    bortle <= 3 -> "낮음" to ScoreExcellent
    bortle <= 5 -> "보통" to ScoreFair
    bortle <= 7 -> "높음" to ScorePoor
    else -> "매우 높음" to ScorePoor
}

private fun weatherEmoji(code: Int): String = when (code) {
    1 -> "🌙"   // 맑음
    3 -> "⛅"   // 구름많음
    4 -> "☁️"  // 흐림
    10 -> "🌧"  // 비
    20 -> "🌨"  // 비/눈
    30 -> "❄️" // 눈
    40 -> "🌦"  // 소나기
    else -> "🌙"
}

// ─── Camping List Bottom Sheet ────────────────────────────────────────────────

@Composable
private fun CampingListContent(
    campings: List<CampingListItem>,
    campingImages: Map<Long, String>,
    userLat: Double,
    userLng: Double,
    state: HomeState,
    onDismiss: () -> Unit,
    onCampingClick: (Long) -> Unit = {}
) {
    var selectedFilter by remember { mutableIntStateOf(0) }
    val filterLabels = listOf("추천순", "거리순", "별보기 지수순", "필터")
    val filterIcons = listOf(
        Icons.Filled.Star,
        Icons.Outlined.LocationOn,
        Icons.Outlined.AutoAwesome,
        Icons.Outlined.Tune
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("가까운 추천 캠핑장", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "닫기", tint = TextPrimary)
            }
        }

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(filterLabels) { idx, label ->
                val selected = selectedFilter == idx
                Surface(
                    onClick = { selectedFilter = idx },
                    color = if (selected) IndigoPrimary else NavyCard,
                    shape = RoundedCornerShape(20.dp),
                    border = if (selected) null else BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            filterIcons[idx],
                            contentDescription = null,
                            tint = if (selected) Color.White else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            label,
                            fontSize = 13.sp,
                            color = if (selected) Color.White else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Camping list
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            campings.forEachIndexed { idx, camping ->
                val seed = Math.abs(camping.id.toInt())
                val campScore = (state.starScore + seed % 15 - 7).coerceIn(60, 98)
                val cloudPct = (state.cloudPercent + seed % 18).coerceIn(0, 100)
                val humidity = (state.humidityValue + seed % 12).coerceIn(0, 100)
                CampingListRow(
                    camping = camping,
                    imageUrl = campingImages[camping.id] ?: camping.thumbnailUrl,
                    idx = idx,
                    userLat = userLat,
                    userLng = userLng,
                    campScore = campScore,
                    cloudPct = cloudPct,
                    humidity = humidity,
                    moonPct = state.moonIllumination,
                    pm10 = state.pm10Value,
                    onClick = { onCampingClick(camping.id) }
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        // Bottom CTA
        Box(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = {},
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                shape = RoundedCornerShape(27.dp)
            ) {
                Icon(Icons.Outlined.Map, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("지도에서 보기", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun CampingListRow(
    camping: CampingListItem,
    imageUrl: String?,
    idx: Int,
    userLat: Double,
    userLng: Double,
    campScore: Int,
    cloudPct: Int,
    humidity: Int,
    moonPct: Int,
    pm10: Double,
    onClick: () -> Unit = {}
) {
    val (badgeLabel, badgeColor) = campingBadge(idx, camping.facilityDivNm)
    val campGrade = when { campScore >= 80 -> "매우 좋음"; campScore >= 60 -> "좋음"; else -> "보통" }
    val gradeColor = when { campScore >= 80 -> CyanPrimary; campScore >= 60 -> Color(0xFF81C784); else -> TextSecondary }
    val distKm = campingDistanceKm(userLat, userLng, camping.mapX, camping.mapY)
    val distText = if (distKm > 0) "%.0fkm".format(distKm) else "--"
    val dustGrade = when { pm10 <= 30 -> "좋음"; pm10 <= 80 -> "보통"; else -> "나쁨" }
    val location = listOfNotNull(camping.doNm, camping.sigunguNm).joinToString(" ").ifBlank { camping.addr1 ?: "" }

    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(10.dp)) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavySurface)
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = camping.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("🏕", fontSize = 30.sp)
                    }
                }
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.padding(6.dp).align(Alignment.TopStart)
                ) {
                    Text(
                        badgeLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(NavyDark.copy(alpha = 0.65f))
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Favorite, contentDescription = "찜", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        camping.name, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        color = TextPrimary, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "$location${if (distText != "--") " | $distText" else ""}",
                        fontSize = 11.sp, color = TextSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${campScore}점", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(6.dp))
                    Text(campGrade, fontSize = 12.sp, color = gradeColor, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    CampStatItem("☁️", "${cloudPct}%", "구름량", Modifier.weight(1f))
                    CampStatItem("💧", "${humidity}%", "습도", Modifier.weight(1f))
                    CampStatItem("🌙", "${moonPct}%", "달 밝기", Modifier.weight(1f))
                    CampStatItem("✨", dustGrade, "미세먼지", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CampStatItem(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 10.sp)
            Spacer(Modifier.width(2.dp))
            Text(value, fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        }
        Text(label, fontSize = 9.sp, color = TextMuted)
    }
}
