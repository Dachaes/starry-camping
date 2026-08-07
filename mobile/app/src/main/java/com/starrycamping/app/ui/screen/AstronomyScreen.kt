package com.starrycamping.app.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starrycamping.app.data.model.*
import com.starrycamping.app.domain.AstronomyCalculator
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.AstronomyUiState
import com.starrycamping.app.ui.viewmodel.AstronomyViewModel
import kotlin.math.*

@Composable
fun AstronomyScreen(vm: AstronomyViewModel) {
    val state by vm.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDark)
    ) {
        if (state.isLoading && state.stars.isEmpty()) {
            LoadingOverlay()
        } else if (state.errorMessage != null && state.stars.isEmpty()) {
            ErrorView(message = state.errorMessage!!, onRetry = { vm.moveToNow() })
        } else {
            AstronomyContent(state = state, vm = vm)
        }
    }
}

@Composable
private fun AstronomyContent(state: AstronomyUiState, vm: AstronomyViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        AstronomyHeader(state)

        // ── Sky Map ─────────────────────────────────────────────────────────
        SkyMapSection(state = state, onConstellationTap = { vm.selectConstellation(it) })

        // ── Time Controls ───────────────────────────────────────────────────
        TimeControlBar(
            displayTime = state.displayTime,
            isNow = state.isNow,
            onPrev = { vm.movePreviousHour() },
            onNext = { vm.moveNextHour() },
            onNow  = { vm.moveToNow() }
        )

        Spacer(Modifier.height(12.dp))

        // ── Visible Constellation List ───────────────────────────────────────
        if (state.visibleConstellations.isNotEmpty()) {
            Text(
                text = "오늘 밤 볼 수 있는 별자리  ${state.visibleConstellations.size}개",
                fontSize = 13.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            ConstellationChipRow(
                constellations = state.visibleConstellations,
                selectedCode = state.selectedConstellationCode,
                onSelect = { vm.selectConstellation(it) }
            )
        }

        // ── Constellation Detail Card ────────────────────────────────────────
        AnimatedVisibility(visible = state.selectedConstellation != null) {
            state.selectedConstellation?.let { c ->
                ConstellationDetailCard(
                    constellation = c,
                    onDismiss = { vm.selectConstellation(null) }
                )
            }
        }

        if (state.isOfflineCache) {
            Text(
                text = "오프라인 캐시 데이터입니다",
                fontSize = 11.sp,
                color = TextMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ── Header ────────────────────────────────────────────────────────────────────

@Composable
private fun AstronomyHeader(state: AstronomyUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(state.locationName, fontSize = 13.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "실시간 별자리",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

// ── Sky Map ───────────────────────────────────────────────────────────────────

@Composable
private fun SkyMapSection(state: AstronomyUiState, onConstellationTap: (String?) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        var canvasSize by remember { mutableStateOf(0f) }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.visibleConstellations, state.constellationLines) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val press = event.changes.firstOrNull() ?: continue
                            if (!press.pressed) continue
                            val pos = press.position
                            val cx = canvasSize / 2f
                            val cy = canvasSize / 2f
                            val r = cx * 0.9f
                            val tapped = findTappedConstellation(
                                state.constellationLines, state.visibleConstellations, pos, cx, cy, r
                            )
                            if (tapped != null || state.selectedConstellationCode != null) {
                                press.consume()
                                onConstellationTap(tapped)
                            }
                        }
                    }
                }
        ) {
            canvasSize = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val skyRadius = (size.minDimension / 2f) * 0.9f

            drawSkyBackground(cx, cy, skyRadius)
            drawAltitudeRings(cx, cy, skyRadius)
            drawConstellationLines(state.constellationLines, state.selectedConstellationCode, cx, cy, skyRadius)
            drawStars(state.stars, cx, cy, skyRadius)
            drawConstellationLabels(state.visibleConstellations, state.selectedConstellationCode, cx, cy, skyRadius)
        }

        // Cardinal direction labels
        CardinalLabels()
    }
}

private fun findTappedConstellation(
    lines: List<ConstellationLineAltAz>,
    visible: List<ConstellationVisibility>,
    pos: Offset,
    cx: Float,
    cy: Float,
    skyRadius: Float
): String? {
    val touchRadius = 60f
    for (v in visible) {
        val conLines = lines.filter { it.constellationCode == v.code }
        for (line in conLines) {
            for (pt in line.points) {
                if (pt.altDeg <= 0) continue
                val proj = AstronomyCalculator.project(pt.altDeg, pt.azimuthDeg, cx, cy, skyRadius) ?: continue
                val dx = pos.x - proj.first
                val dy = pos.y - proj.second
                if (sqrt(dx * dx + dy * dy) < touchRadius) return v.code
            }
        }
    }
    return null
}

private fun DrawScope.drawSkyBackground(cx: Float, cy: Float, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0A1428), Color(0xFF060C1A)),
            center = Offset(cx, cy),
            radius = r
        ),
        radius = r,
        center = Offset(cx, cy)
    )
    // Horizon ring
    drawCircle(
        color = Color(0xFF1A2744),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawAltitudeRings(cx: Float, cy: Float, skyRadius: Float) {
    // 60° altitude ring
    drawCircle(
        color = Color(0x331A2744),
        radius = skyRadius * (30f / 90f),
        center = Offset(cx, cy),
        style = Stroke(width = 1f)
    )
    // 30° altitude ring
    drawCircle(
        color = Color(0x221A2744),
        radius = skyRadius * (60f / 90f),
        center = Offset(cx, cy),
        style = Stroke(width = 1f)
    )
}

private fun DrawScope.drawConstellationLines(
    lines: List<ConstellationLineAltAz>,
    selectedCode: String?,
    cx: Float, cy: Float, skyRadius: Float
) {
    for (line in lines) {
        val isSelected = line.constellationCode == selectedCode
        val alpha = if (selectedCode == null) 0.45f else if (isSelected) 0.9f else 0.12f
        val strokeWidth = if (isSelected) 2.0f else 1.0f
        val color = if (isSelected) Color(0xFF4FC3F7) else Color(0xFF4A6890)

        val pts = line.points
        for (i in 0 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            if (a.altDeg <= 0.0 && b.altDeg <= 0.0) continue
            val pA = AstronomyCalculator.project(a.altDeg, a.azimuthDeg, cx, cy, skyRadius) ?: continue
            val pB = AstronomyCalculator.project(b.altDeg, b.azimuthDeg, cx, cy, skyRadius) ?: continue
            drawLine(
                color = color.copy(alpha = alpha),
                start = Offset(pA.first, pA.second),
                end = Offset(pB.first, pB.second),
                strokeWidth = strokeWidth
            )
        }
    }
}

private fun DrawScope.drawStars(stars: List<StarAltAz>, cx: Float, cy: Float, skyRadius: Float) {
    for (star in stars) {
        if (star.altDeg <= 0.0) continue
        val proj = AstronomyCalculator.project(star.altDeg, star.azimuthDeg, cx, cy, skyRadius) ?: continue
        val r = AstronomyCalculator.magnitudeToRadius(star.magnitude)
        val alpha = AstronomyCalculator.magnitudeToAlpha(star.magnitude)
        val altAlpha = if (star.altDeg < 10.0) (star.altDeg / 10.0).toFloat() * alpha else alpha
        val argb = AstronomyCalculator.bvToColorArgb(star.bvIndex)
        val color = Color(argb).copy(alpha = altAlpha)
        drawCircle(color = color, radius = r, center = Offset(proj.first, proj.second))
        // Glow for bright stars
        if (star.magnitude < 2.0f) {
            drawCircle(
                color = color.copy(alpha = altAlpha * 0.2f),
                radius = r * 2.5f,
                center = Offset(proj.first, proj.second)
            )
        }
    }
}

private fun DrawScope.drawConstellationLabels(
    visible: List<ConstellationVisibility>,
    selectedCode: String?,
    cx: Float, cy: Float, skyRadius: Float
) {
    // Labels drawn via Canvas text are complex; we rely on the overlay composable
    // Just draw a highlight circle for selected constellation center
    if (selectedCode != null) {
        val c = visible.find { it.code == selectedCode } ?: return
        if (c.labelRaDeg != null && c.labelDecDeg != null) return // handled by label overlay
        val proj = AstronomyCalculator.project(c.maxAltDeg.coerceAtLeast(5.0), c.centroidAzDeg, cx, cy, skyRadius) ?: return
        drawCircle(
            color = Color(0x334FC3F7),
            radius = 30f,
            center = Offset(proj.first, proj.second)
        )
    }
}

@Composable
private fun CardinalLabels() {
    Box(modifier = Modifier.fillMaxSize()) {
        Text("북", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
        Text("남", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
        Text("동", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp))
        Text("서", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp))
    }
}

// ── Time Controls ─────────────────────────────────────────────────────────────

@Composable
private fun TimeControlBar(
    displayTime: String,
    isNow: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onNow: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NavyCard)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "-1시간", tint = TextSecondary)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(displayTime, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            if (!isNow) {
                Text("실시간이 아님", fontSize = 10.sp, color = TextMuted)
            }
        }

        IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "+1시간", tint = TextSecondary)
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isNow) CyanPrimary.copy(alpha = 0.15f) else IndigoPrimary.copy(alpha = 0.2f))
                .clickable { onNow() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = "현재",
                fontSize = 12.sp,
                color = if (isNow) CyanPrimary else TextSecondary,
                fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

// ── Constellation Chip Row ─────────────────────────────────────────────────────

@Composable
private fun ConstellationChipRow(
    constellations: List<ConstellationVisibility>,
    selectedCode: String?,
    onSelect: (String?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(constellations, key = { it.code }) { c ->
            val isSelected = c.code == selectedCode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) CyanPrimary else NavyCard)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) CyanPrimary else NavyBorder,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable { onSelect(if (isSelected) null else c.code) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = c.koreanName,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) NavyDark else TextPrimary
                    )
                    Text(
                        text = "${c.maxAltDeg.toInt()}°",
                        fontSize = 10.sp,
                        color = if (isSelected) NavyDark.copy(alpha = 0.7f) else TextMuted
                    )
                }
            }
        }
    }
}

// ── Constellation Detail Card ─────────────────────────────────────────────────

@Composable
private fun ConstellationDetailCard(constellation: ConstellationVisibility, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard),
        border = BorderStroke(1.dp, NavyBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = constellation.koreanName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    constellation.englishName?.let {
                        Text(it, fontSize = 12.sp, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "닫기", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Altitude & direction info
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                InfoChip(label = "최고 고도", value = "${constellation.maxAltDeg.toInt()}°")
                InfoChip(label = "방향", value = AstronomyCalculator.azToDirectionKo(constellation.centroidAzDeg))
                constellation.bestSeason?.let { InfoChip(label = "최적 계절", value = seasonToKo(it)) }
            }

            // Description
            constellation.descriptionKo?.let { desc ->
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = NavyBorder, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                Text(desc, fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp)
            }

            // Observation tip
            constellation.observationTipKo?.let { tip ->
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(IndigoPrimary.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = CyanLight, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tip,
                        fontSize = 12.sp,
                        color = CyanLight,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.sp, color = TextMuted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = CyanLight)
    }
}

private fun seasonToKo(season: String): String = when (season.uppercase()) {
    "SPRING" -> "봄"
    "SUMMER" -> "여름"
    "AUTUMN", "FALL" -> "가을"
    "WINTER" -> "겨울"
    else -> season
}

// ── Loading & Error ───────────────────────────────────────────────────────────

@Composable
private fun LoadingOverlay() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = CyanPrimary)
            Spacer(Modifier.height(16.dp))
            Text("별자리 데이터 로딩 중...", fontSize = 14.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text(message, fontSize = 14.sp, color = TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Text("다시 시도", color = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}
