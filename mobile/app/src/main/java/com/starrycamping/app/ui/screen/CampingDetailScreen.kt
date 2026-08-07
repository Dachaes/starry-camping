package com.starrycamping.app.ui.screen

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.starrycamping.app.data.model.*
import com.starrycamping.app.ui.components.StarGauge
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.CampingDetailState
import com.starrycamping.app.ui.viewmodel.CampingDetailViewModel

@Composable
fun CampingDetailScreen(
    campingId: Long,
    onBack: () -> Unit
) {
    val vm: CampingDetailViewModel = viewModel(
        key = "detail_$campingId",
        factory = CampingDetailViewModel.Factory(campingId)
    )
    val state by vm.state.collectAsState()

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(NavyDark)) {
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyanPrimary, strokeWidth = 3.dp)
            }
            state.error != null -> DetailErrorContent(state.error!!, onRetry = vm::load, onBack = onBack)
            else -> DetailContent(state = state, onBack = onBack)
        }
    }
}

@Composable
private fun DetailContent(state: CampingDetailState, onBack: () -> Unit) {
    val camping = state.camping ?: return

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        // Hero image
        item { HeroSection(camping = camping, onBack = onBack) }

        // Name / tags / score
        item { InfoHeaderSection(camping = camping, state = state) }

        // Action buttons
        item { ActionButtonsSection(camping = camping) }

        // 4 info cards
        item { InfoCardsSection(state = state) }

        // Facilities
        if (!camping.sbrsCl.isNullOrBlank()) {
            item { FacilitiesSection(sbrsCl = camping.sbrsCl) }
        }

        // Introduction
        if (!camping.intro.isNullOrBlank() || !camping.lineIntro.isNullOrBlank()) {
            item { IntroSection(camping = camping) }
        }

        // Nearby attractions (wellness)
        if (state.wellnessItems.isNotEmpty()) {
            item { DetailNearbyAttractions(items = state.wellnessItems) }
        }

        // Location & map
        item { LocationSection(camping = camping) }

        item { Spacer(Modifier.height(48.dp)) }
    }
}

// ─── Hero Section ─────────────────────────────────────────────────────────────

@Composable
private fun HeroSection(camping: CampingDetail, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        if (!camping.firstImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = camping.firstImageUrl,
                contentDescription = camping.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0D2040), Color(0xFF0A1128))
                        )
                    )
            ) {
                Text("🏕", fontSize = 72.sp, modifier = Modifier.align(Alignment.Center))
            }
        }

        // Gradient overlay at bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to Color.Transparent,
                        1f to NavyDark.copy(alpha = 0.85f)
                    )
                )
        )

        // Top buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButtonOverlay(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "뒤로", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButtonOverlay(onClick = {}) {
                    Icon(Icons.Outlined.Share, contentDescription = "공유", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                IconButtonOverlay(onClick = {}) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = "찜", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun IconButtonOverlay(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(NavyDark.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

// ─── Info Header ──────────────────────────────────────────────────────────────

@Composable
private fun InfoHeaderSection(camping: CampingDetail, state: CampingDetailState) {
    val location = listOfNotNull(camping.doNm, camping.sigunguNm).joinToString(" ").ifBlank { null }
    val tags = buildTags(camping)
    val gradeColor = when {
        state.starScore >= 80 -> CyanPrimary
        state.starScore >= 60 -> Color(0xFF81C784)
        else -> ScoreFair
    }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        // Location chip
        if (location != null) {
            Surface(
                color = NavyCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, NavyBorder)
            ) {
                Text(
                    location,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // Name
        Text(
            camping.name ?: "캠핑장",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(Modifier.height(10.dp))

        // Tags row + star score box
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tags
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    Surface(
                        color = IndigoPrimary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            tag, fontSize = 11.sp, color = Color(0xFFADB5FF),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Star score card
            Surface(
                color = NavyCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NavyBorder),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("별 보기 점수", fontSize = 10.sp, color = TextSecondary)
                        }
                        Text(
                            "${state.starScore}점",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = gradeColor
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Rating row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = StarYellow, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("${state.starScore}점", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Text(state.starGrade, fontSize = 14.sp, color = gradeColor, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(6.dp))
            Text("•", fontSize = 12.sp, color = TextMuted)
            Spacer(Modifier.width(6.dp))
            Text("리뷰 보기", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

// ─── Action Buttons ───────────────────────────────────────────────────────────

@Composable
private fun ActionButtonsSection(camping: CampingDetail) {
    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                val url = camping.resveUrl?.takeIf { it.isNotBlank() }
                    ?: camping.homepage?.takeIf { it.isNotBlank() }
                if (url != null) {
                    val fullUrl = if (url.startsWith("http")) url else "https://$url"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl)))
                } else {
                    Toast.makeText(context, "예약 정보가 없습니다", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.weight(1.2f).height(46.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("예약하기", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
        }
        OutlinedButton(
            onClick = {
                val lat = camping.mapY
                val lng = camping.mapX
                if (lat != null && lng != null) {
                    val name = Uri.encode(camping.name ?: "캠핑장")
                    val url = "https://map.kakao.com/link/to/$name,$lat,$lng"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } else {
                    Toast.makeText(context, "위치 정보가 없습니다", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NavyBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Outlined.NearMe, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("길찾기", fontSize = 13.sp, maxLines = 1)
        }
        OutlinedButton(
            onClick = {},
            modifier = Modifier.weight(1f).height(46.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NavyBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("즐겨찾기", fontSize = 13.sp, maxLines = 1, softWrap = false)
        }
    }
}

// ─── 4 Info Cards ─────────────────────────────────────────────────────────────

@Composable
private fun InfoCardsSection(state: CampingDetailState) {
    val weather = state.currentWeather
    val moon = state.moonCalendar?.today
    val pollution = state.lightPollution

    Column(modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)) {
        Text(
            "오늘 별 보기 정보",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 0.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Star score gauge
            item {
                InfoCard(title = "오늘 별 보기 점수") {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        StarGauge(score = state.starScore, grade = state.starGrade, size = 110.dp)
                    }
                    Text("21:00 기준", fontSize = 10.sp, color = TextMuted)
                }
            }

            // Card 2: Weather
            item {
                InfoCard(title = "날씨") {
                    if (weather != null) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(detailWeatherEmoji(weather.weatherCode), fontSize = 34.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("${weather.temperature.toInt()}°C", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(weather.weatherDescription, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        WeatherStatRow("습도", "${weather.humidity}%")
                        Spacer(Modifier.height(2.dp))
                        WeatherStatRow("바람", "${weather.windDirection} ${"%.1f".format(weather.windSpeed)}m/s")
                    } else {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text("정보 없음", fontSize = 12.sp, color = TextMuted)
                        }
                    }
                }
            }

            // Card 3: Moon
            item {
                InfoCard(title = "달 밝기") {
                    if (moon != null) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(moon.phaseEmoji, fontSize = 38.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("${moon.illumination}%", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCE93D8))
                                Text(moon.phaseName, fontSize = 10.sp, color = TextSecondary)
                            }
                        }
                        if (!moon.moonrise.isNullOrBlank()) {
                            WeatherStatRow("달 뜨는 시간", moon.moonrise)
                        }
                    } else {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text("🌙", fontSize = 38.sp)
                        }
                    }
                }
            }

            // Card 4: Light pollution
            item {
                InfoCard(title = "광해 (빛 공해)") {
                    if (pollution != null) {
                        val (grade, gradeColor) = bortleGradeLabel(pollution.bortle)
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("✨", fontSize = 34.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(grade, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = gradeColor)
                                Text("(${pollution.bortle}등급)", fontSize = 10.sp, color = TextSecondary)
                            }
                        }
                        Text(
                            pollution.bortleDescription.take(12),
                            fontSize = 10.sp, color = TextMuted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text("✨", fontSize = 38.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.width(140.dp).height(200.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun WeatherStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 10.sp, color = TextMuted)
        Text(value, fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
    }
}

// ─── Facilities ───────────────────────────────────────────────────────────────

@Composable
private fun FacilitiesSection(sbrsCl: String) {
    val items = sbrsCl.split(",").map { it.trim() }.filter { it.isNotBlank() }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("주요 시설", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(12.dp))
        Surface(
            color = NavyCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(items) { facility ->
                    FacilityItem(facility)
                }
            }
        }
    }
}

@Composable
private fun FacilityItem(name: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(NavySurface),
            contentAlignment = Alignment.Center
        ) {
            Text(facilityEmoji(name), fontSize = 22.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(name, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ─── Introduction ─────────────────────────────────────────────────────────────

@Composable
private fun IntroSection(camping: CampingDetail) {
    var expanded by remember { mutableStateOf(false) }
    val text = camping.intro ?: camping.lineIntro ?: return

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text("캠핑장 소개", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        Surface(
            color = NavyCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text,
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 20.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = if (expanded) TextOverflow.Visible else TextOverflow.Ellipsis
                    )
                    if (text.length > 100) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (expanded) "접기" else "더보기 >",
                            fontSize = 12.sp,
                            color = CyanPrimary,
                            modifier = Modifier.clickable { expanded = !expanded }
                        )
                    }
                }
                if (!camping.thumbnailUrl.isNullOrBlank() || !camping.firstImageUrl.isNullOrBlank()) {
                    Spacer(Modifier.width(10.dp))
                    AsyncImage(
                        model = camping.thumbnailUrl ?: camping.firstImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(90.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}

// ─── Nearby Attractions ───────────────────────────────────────────────────────

@Composable
private fun DetailNearbyAttractions(items: List<WellnessItem>) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("주변 관광지", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Text("더보기 >", fontSize = 12.sp, color = CyanPrimary)
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { item ->
                val distText = item.distanceM?.let { m ->
                    if (m >= 1000) "%.1fkm".format(m / 1000.0) else "${m}m"
                } ?: ""

                Box(
                    modifier = Modifier
                        .width(110.dp)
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
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000))))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            item.title, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (distText.isNotBlank()) {
                            Text(distText, fontSize = 10.sp, color = Color(0xFFBBBBBB))
                        }
                    }
                }
            }
        }
    }
}

// ─── Location & Map ───────────────────────────────────────────────────────────

@Composable
private fun LocationSection(camping: CampingDetail) {
    val context = LocalContext.current
    val address = camping.addr1 ?: listOfNotNull(camping.doNm, camping.sigunguNm).joinToString(" ")
    val lat = camping.mapY
    val lng = camping.mapX

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("위치 및 지도", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        Surface(
            color = NavyCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth().height(220.dp)
        ) {
            Box {
                if (lat != null && lng != null) {
                    OsmMapView(
                        lat = lat,
                        lng = lng,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D1E3A)))
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = Color(0xFF1A2744)
                        for (i in 0..10) drawLine(lineColor, Offset(size.width / 10 * i, 0f), Offset(size.width / 10 * i, size.height), 1f)
                        for (i in 0..6) drawLine(lineColor, Offset(0f, size.height / 6 * i), Offset(size.width, size.height / 6 * i), 1f)
                    }
                }

                // 하단 정보 바
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(NavyDark.copy(alpha = 0.88f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(IndigoPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            camping.name ?: "캠핑장",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (address.isNotBlank()) {
                            Text(address, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        color = IndigoPrimary,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable {
                            if (lat != null && lng != null) {
                                val name = Uri.encode(camping.name ?: "캠핑장")
                                val url = "https://map.kakao.com/link/map/$name,$lat,$lng"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("지도보기", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(3.dp))
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmMapView(lat: Double, lng: Double, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Configuration.getInstance().userAgentValue = ctx.packageName
            org.osmdroid.views.MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                isTilesScaledToDpi = true
                controller.setZoom(15.0)
                controller.setCenter(GeoPoint(lat, lng))
                val marker = Marker(this).apply {
                    position = GeoPoint(lat, lng)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                overlays.add(marker)
            }
        }
    )
}

// ─── Error ────────────────────────────────────────────────────────────────────

@Composable
private fun DetailErrorContent(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start).padding(start = 8.dp)) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "뒤로", tint = TextPrimary)
        }
        Spacer(Modifier.weight(1f))
        Text("⚠️", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text(message, fontSize = 14.sp, color = TextSecondary)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
        ) {
            Text("다시 시도", color = Color.White)
        }
        Spacer(Modifier.weight(1f))
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun buildTags(camping: CampingDetail): List<String> {
    val tags = mutableListOf<String>()
    camping.indutyList?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.take(2)?.let { tags.addAll(it) }
    camping.facilityDivNm?.trim()?.takeIf { it.isNotBlank() && !tags.contains(it) }?.let { tags.add(it) }
    return tags.take(3).ifEmpty { listOf("캠핑장") }
}

private fun facilityEmoji(name: String): String = when {
    name.contains("전기") -> "⚡"
    name.contains("온수") -> "🚿"
    name.contains("무선") || name.contains("인터넷") || name.contains("wifi", ignoreCase = true) -> "📶"
    name.contains("장작") -> "🪵"
    name.contains("화장실") -> "🚻"
    name.contains("샤워") -> "🛁"
    name.contains("마트") || name.contains("편의점") -> "🏪"
    name.contains("트레일러") || name.contains("카라반") -> "🚐"
    name.contains("수영") || name.contains("물놀이") -> "🏊"
    name.contains("놀이") -> "🎠"
    name.contains("반려") || name.contains("애완") -> "🐾"
    name.contains("낚시") -> "🎣"
    else -> "🏕"
}

private fun bortleGradeLabel(bortle: Int): Pair<String, Color> = when {
    bortle <= 2 -> "매우 낮음" to ScoreExcellent
    bortle <= 4 -> "낮음" to ScoreGood
    bortle <= 6 -> "보통" to ScoreFair
    else -> "높음" to ScorePoor
}

private fun detailWeatherEmoji(code: Int): String = when (code) {
    1 -> "🌙"   // 맑음
    3 -> "⛅"   // 구름많음
    4 -> "☁️"  // 흐림
    10 -> "🌧"  // 비
    20 -> "🌨"  // 비/눈
    30 -> "❄️" // 눈
    40 -> "🌦"  // 소나기
    else -> "🌙"
}
