package com.starrycamping.app.ui.screen

import androidx.compose.foundation.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.starrycamping.app.data.model.*
import com.starrycamping.app.ui.components.StarGauge
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.StarIndexScreenState
import com.starrycamping.app.ui.viewmodel.StarIndexViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.*

@Composable
fun StarIndexScreen(
    vm: StarIndexViewModel,
    onCampingClick: (Long) -> Unit = {}
) {
    val state by vm.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDark)
    ) {
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyanPrimary, strokeWidth = 3.dp)
            }
            state.error != null -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("⚠️", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text(state.error!!, fontSize = 14.sp, color = TextSecondary)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { vm.loadData() },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) { Text("다시 시도", color = Color.White) }
            }
            else -> StarIndexContent(state, vm::loadData, onCampingClick)
        }
    }
}

@Composable
private fun StarIndexContent(
    state: StarIndexScreenState,
    onRefresh: () -> Unit,
    onCampingClick: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { TopBar(state, onRefresh) }
        item { Spacer(Modifier.height(16.dp)) }
        item { ScoreAndRadarCard(state) }
        item { Spacer(Modifier.height(12.dp)) }
        item { FactorCardsSection(state) }
        item { Spacer(Modifier.height(12.dp)) }
        item { HourlyChartCard(state) }
        item { Spacer(Modifier.height(12.dp)) }
        item { ThreeDaySection(state) }
        item { Spacer(Modifier.height(12.dp)) }
        item { TopRankingsSection(state, onCampingClick) }
        item { Spacer(Modifier.height(12.dp)) }
        item { AlarmCard() }
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────

@Composable
private fun TopBar(state: StarIndexScreenState, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("별 보기 지수", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("별을 보기 좋은 정도를 종합적으로 평가했어요.", fontSize = 12.sp, color = TextSecondary)
        }
        Surface(
            color = NavyCard,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.clickable { onRefresh() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(state.locationName, fontSize = 12.sp, color = TextPrimary)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

// ─── Score + Radar Card ───────────────────────────────────────────────────────

@Composable
private fun ScoreAndRadarCard(state: StarIndexScreenState) {
    val si = state.starIndex
    val score = si?.totalScore?.toInt() ?: 0
    val grade = si?.grade ?: ""

    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: score gauge
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StarGauge(score = score, grade = grade, size = 140.dp)
                Spacer(Modifier.height(8.dp))
                val gradeMsg = when {
                    score >= 80 -> "오늘은 별 관측을 위한 최적의 조건이에요!"
                    score >= 65 -> "별 보기에 좋은 조건이에요."
                    score >= 50 -> "별 보기가 가능한 날이에요."
                    else -> "별 보기 가시거리가 낮아요."
                }
                Text(
                    gradeMsg,
                    fontSize = 11.sp, color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
                if (state.updateTime.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    val today = LocalDate.now(ZoneId.of("Asia/Seoul"))
                    Text(
                        "${today.monthValue}월 ${today.dayOfMonth}일 ${state.updateTime} 기준",
                        fontSize = 10.sp, color = TextMuted
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Right: radar chart
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("종합 요인 분석", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                RadarChart(si, modifier = Modifier.size(160.dp))
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDot(color = CyanPrimary, label = "현재")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp, 2.dp).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, color = TextMuted)
    }
}

@Composable
private fun RadarChart(index: StarIndexResponse?, modifier: Modifier) {
    val factors = index?.let {
        listOf(
            it.lightPollution.score / 100f,
            it.cloudCover.score / 100f,
            it.airQuality.score / 100f,
            it.moonBrightness.score / 100f,
            it.humidity.score / 100f,
            it.weather.score / 100f
        )
    } ?: List(6) { 0.5f }

    val labels = listOf("빛공해", "구름량", "미세먼지", "달밝기", "습도", "강수확률")
    val n = 6
    val textMeasurer = rememberTextMeasurer()
    val gridColor = Color(0xFF1E3358)
    val dataColor = CyanPrimary

    Canvas(modifier = modifier) {
        val cx = size.width / 2
        val cy = size.height / 2
        val maxR = size.minDimension / 2f * 0.55f
        val labelR = size.minDimension / 2f * 0.90f
        val step = (2 * PI / n).toFloat()
        val startAngle = (-PI / 2).toFloat()

        // Grid rings
        for (ring in 1..4) {
            val r = maxR * ring / 4f
            val path = Path()
            for (i in 0 until n) {
                val a = startAngle + step * i
                val x = cx + r * cos(a)
                val y = cy + r * sin(a)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, gridColor, style = Stroke(0.8.dp.toPx()))
        }

        // Axes
        for (i in 0 until n) {
            val a = startAngle + step * i
            drawLine(gridColor, Offset(cx, cy), Offset(cx + maxR * cos(a), cy + maxR * sin(a)), 0.8.dp.toPx())
        }

        // Data polygon
        val dataPath = Path()
        factors.forEachIndexed { i, score ->
            val a = startAngle + step * i
            val r = maxR * score.coerceIn(0f, 1f)
            val x = cx + r * cos(a)
            val y = cy + r * sin(a)
            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
        }
        dataPath.close()
        drawPath(dataPath, dataColor.copy(alpha = 0.25f))
        drawPath(dataPath, dataColor, style = Stroke(1.5.dp.toPx()))

        // Dots at vertices
        factors.forEachIndexed { i, score ->
            val a = startAngle + step * i
            val r = maxR * score.coerceIn(0f, 1f)
            drawCircle(dataColor, 3.dp.toPx(), Offset(cx + r * cos(a), cy + r * sin(a)))
        }

        // Labels
        labels.forEachIndexed { i, label ->
            val a = startAngle + step * i
            val lx = cx + labelR * cos(a)
            val ly = cy + labelR * sin(a)
            val measured = textMeasurer.measure(
                label,
                style = TextStyle(fontSize = 9.sp, color = TextSecondary)
            )
            drawText(
                measured,
                topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f)
            )
        }
    }
}

// ─── Factor Cards ─────────────────────────────────────────────────────────────

@Composable
private fun FactorCardsSection(state: StarIndexScreenState) {
    val si = state.starIndex
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("조건별 지수", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (si != null) {
                item { FactorCard("빛공해", "💡", si.lightPollution.score, si.lightPollution.detail) }
                item { FactorCard("구름량", "☁️", si.cloudCover.score, si.cloudCover.detail) }
                item { FactorCard("미세먼지", "🌿", si.airQuality.score, si.airQuality.detail.substringBefore(" /").trim()) }
                item { FactorCard("달 밝기", "🌙", si.moonBrightness.score, si.moonBrightness.detail.substringBefore("(").trim()) }
                item { FactorCard("습도", "💧", si.humidity.score, si.humidity.detail) }
                item { FactorCard("강수확률", "☔", si.weather.score, si.weather.detail) }
            }
        }
    }
}

@Composable
private fun FactorCard(label: String, emoji: String, score: Int, detail: String) {
    val (gradeText, gradeColor) = factorGrade(score)
    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.width(80.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 10.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                detail.take(8),
                fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(gradeText, fontSize = 10.sp, color = gradeColor, fontWeight = FontWeight.Medium)
        }
    }
}

// ─── Hourly Chart ─────────────────────────────────────────────────────────────

@Composable
private fun HourlyChartCard(state: StarIndexScreenState) {
    var showTomorrow by remember { mutableStateOf(false) }

    val now = remember { java.time.LocalDateTime.now(ZoneId.of("Asia/Seoul")) }
    val allHourly = state.hourlyWeather
    val si = state.starIndex

    val targetHours = listOf(18, 19, 20, 21, 22, 23, 0, 1)

    // Filter for tonight or tomorrow night
    val points: List<Pair<String, Int>> = remember(allHourly, showTomorrow, si) {
        val baseDate = if (showTomorrow) now.toLocalDate().plusDays(1) else now.toLocalDate()
        val nextDate = baseDate.plusDays(1)

        targetHours.mapNotNull { h ->
            val targetDate = if (h >= 18) baseDate else nextDate
            val dt = allHourly.find { w ->
                val parsed = parseHourlyDateTime(w.dateTime)
                parsed?.toLocalDate() == targetDate && parsed.hour == h
            }
            if (dt != null) {
                val score = approxHourlyScore(dt, si)
                "${h}시" to score
            } else null
        }
    }

    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("시간대별 별 보기 지수", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    }
                }
                // Today / Tomorrow tabs
                Surface(color = NavySurface, shape = RoundedCornerShape(8.dp)) {
                    Row {
                        TabChip("오늘", !showTomorrow) { showTomorrow = false }
                        TabChip("내일", showTomorrow) { showTomorrow = true }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (points.isNotEmpty()) {
                HourlyLineChart(
                    points = points,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                )
            } else {
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    Text("야간 시간대 데이터가 없습니다", fontSize = 13.sp, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) IndigoPrimary else Color.Transparent
    val textColor = if (selected) Color.White else TextSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.sp, color = textColor, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HourlyLineChart(points: List<Pair<String, Int>>, modifier: Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val lineColor = CyanPrimary
    val dotColor = CyanPrimary
    val highlightColor = IndigoPrimary

    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas

        val padLeft = 12.dp.toPx()
        val padRight = 12.dp.toPx()
        val padTop = 24.dp.toPx()
        val padBottom = 24.dp.toPx()

        val chartW = size.width - padLeft - padRight
        val chartH = size.height - padTop - padBottom
        val n = points.size
        val xStep = if (n > 1) chartW / (n - 1).toFloat() else chartW

        val scores = points.map { it.second }
        val minS = (scores.minOrNull() ?: 0).coerceAtMost(60)
        val maxS = (scores.maxOrNull() ?: 100).coerceAtLeast(80)
        val range = (maxS - minS).toFloat().coerceAtLeast(1f)

        fun xPos(i: Int) = padLeft + xStep * i
        fun yPos(s: Int) = padTop + chartH * (1f - (s - minS) / range)

        // Gradient fill under line
        val fillPath = Path()
        fillPath.moveTo(xPos(0), yPos(scores[0]))
        for (i in 1 until n) fillPath.lineTo(xPos(i), yPos(scores[i]))
        fillPath.lineTo(xPos(n - 1), padTop + chartH)
        fillPath.lineTo(xPos(0), padTop + chartH)
        fillPath.close()
        drawPath(
            fillPath,
            Brush.verticalGradient(
                listOf(CyanPrimary.copy(alpha = 0.25f), Color.Transparent),
                startY = padTop, endY = padTop + chartH
            )
        )

        // Line path
        val linePath = Path()
        linePath.moveTo(xPos(0), yPos(scores[0]))
        for (i in 1 until n) linePath.lineTo(xPos(i), yPos(scores[i]))
        drawPath(linePath, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Dots and labels
        points.forEachIndexed { i, (label, score) ->
            val x = xPos(i)
            val y = yPos(score)

            // Score label above dot
            val scoreTxt = textMeasurer.measure("$score", TextStyle(fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
            drawText(scoreTxt, topLeft = Offset(x - scoreTxt.size.width / 2f, y - 18.dp.toPx()))

            // Dot
            drawCircle(Color(0xFF0B1A35), 5.dp.toPx(), Offset(x, y))
            drawCircle(dotColor, 4.dp.toPx(), Offset(x, y), style = Stroke(1.5.dp.toPx()))

            // Hour label below
            val hourTxt = textMeasurer.measure(label, TextStyle(fontSize = 10.sp, color = TextSecondary))
            drawText(hourTxt, topLeft = Offset(x - hourTxt.size.width / 2f, padTop + chartH + 6.dp.toPx()))
        }
    }
}

// ─── 3-Day Forecast ───────────────────────────────────────────────────────────

@Composable
private fun ThreeDaySection(state: StarIndexScreenState) {
    val si = state.starIndex
    val hourly = state.hourlyWeather
    val now = remember { java.time.LocalDateTime.now(ZoneId.of("Asia/Seoul")) }
    val today = now.toLocalDate()

    val days = remember(hourly, si) {
        (0..2).map { offset ->
            val date = today.plusDays(offset.toLong())
            val nextDate = date.plusDays(1)
            val label = when (offset) { 0 -> "오늘"; 1 -> "내일"; else -> "모레" }
            val dateLabel = "${date.monthValue}.${date.dayOfMonth}"

            val nightHours = hourly.filter { w ->
                val dt = parseHourlyDateTime(w.dateTime) ?: return@filter false
                (dt.toLocalDate() == date && dt.hour >= 18) ||
                (dt.toLocalDate() == nextDate && dt.hour <= 3)
            }
            val avgScore = if (nightHours.isNotEmpty()) {
                nightHours.map { approxHourlyScore(it, si) }.average().toInt()
            } else si?.totalScore?.toInt() ?: 0

            val weatherCode = nightHours.firstOrNull()?.weatherCode ?: 0
            val emoji = when (weatherCode) {
                1 -> "✨"   // 맑음
                3 -> "⛅"   // 구름많음
                4 -> "☁️"  // 흐림
                10 -> "🌧"  // 비
                20 -> "🌨"  // 비/눈
                30 -> "❄️" // 눈
                40 -> "🌦"  // 소나기
                else -> "🌙"
            }
            Triple("$label ($dateLabel)", avgScore, emoji)
        }
    }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text("3일 예보", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { (label, score, emoji) ->
                val (gradeText, gradeColor) = factorGrade(score)
                Surface(
                    color = NavyCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(label, fontSize = 11.sp, color = TextSecondary)
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(emoji, fontSize = 20.sp)
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text("${score}점", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(gradeText, fontSize = 11.sp, color = gradeColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── TOP 5 Rankings ───────────────────────────────────────────────────────────

@Composable
private fun TopRankingsSection(state: StarIndexScreenState, onCampingClick: (Long) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("관측지 랭킹 TOP 5", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Text("전체 보기 >", fontSize = 12.sp, color = CyanPrimary)
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            color = NavyCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, NavyBorder)
        ) {
            Column {
                if (state.topRankings.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CyanPrimary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                } else {
                    state.topRankings.forEachIndexed { idx, item ->
                        RankingRow(
                            item = item,
                            imageUrl = item.campingId?.let { state.rankingImages[it] },
                            onCampingClick = onCampingClick
                        )
                        if (idx < state.topRankings.lastIndex) {
                            HorizontalDivider(color = NavyBorder, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingRow(item: StarRankItem, imageUrl: String?, onCampingClick: (Long) -> Unit) {
    val score = item.totalScore.toInt()
    val scoreColor = when {
        score >= 80 -> CyanPrimary
        score >= 65 -> Color(0xFF81C784)
        score >= 50 -> ScoreFair
        else -> ScorePoor
    }
    val rankColor = when (item.rank) {
        1 -> Color(0xFFFFD700)
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> TextMuted
    }
    val thumbBgGradient = Brush.linearGradient(
        when {
            score >= 80 -> listOf(Color(0xFF004455), Color(0xFF006677))
            score >= 65 -> listOf(Color(0xFF003322), Color(0xFF005544))
            else -> listOf(Color(0xFF1A2744), Color(0xFF0D1E3A))
        }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { item.campingId?.let { onCampingClick(it) } }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank badge
        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            if (item.rank <= 3) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(rankColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${item.rank}", fontSize = 12.sp, color = rankColor, fontWeight = FontWeight.Bold)
                }
            } else {
                Text("${item.rank}", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.width(10.dp))

        // Thumbnail — API 이미지 or 점수 기반 gradient fallback
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(thumbBgGradient),
            contentAlignment = Alignment.Center
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = scoreColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${score}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        // Name + location
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name ?: "캠핑장",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            val location = listOfNotNull(item.doNm, item.sigunguNm).joinToString(" ")
            if (location.isNotBlank()) {
                Text(location, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Score
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${score}점", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = scoreColor)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
        }
    }
}

// ─── Alarm Settings ───────────────────────────────────────────────────────────

@Composable
private fun AlarmCard() {
    var alarmEnabled by remember { mutableStateOf(true) }
    var threshold by remember { mutableStateOf("80점 이상") }

    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("알림 설정", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    "별 보기 지수가 설정한 기준보다 높아지면 알려드릴게요.",
                    fontSize = 11.sp, color = TextSecondary, lineHeight = 16.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = NavySurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("알림 기준", fontSize = 10.sp, color = TextMuted)
                        Spacer(Modifier.width(4.dp))
                        Text(threshold, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Switch(
                    checked = alarmEnabled,
                    onCheckedChange = { alarmEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CyanPrimary,
                        uncheckedTrackColor = NavySurface
                    ),
                    modifier = Modifier.height(24.dp).scale(0.8f)
                )
            }
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun parseHourlyDateTime(dateTime: String): LocalDateTime? {
    val s = dateTime.take(19).replace(" ", "T")
    return try {
        LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
    } catch (e: Exception) {
        try { LocalDateTime.parse(s.take(16), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")) }
        catch (e2: Exception) { null }
    }
}

private fun approxHourlyScore(w: HourlyWeather, si: StarIndexResponse?): Int {
    val cloudScore = when (w.weatherCode) {
        1 -> 100   // 맑음
        3 -> 50    // 구름많음
        4 -> 15    // 흐림
        else -> 0  // 비/눈/소나기
    }
    val precipScore = (100 - w.precipProbability).coerceIn(0, 100)
    return if (si == null) {
        (cloudScore * 0.65 + precipScore * 0.35).toInt()
    } else {
        (precipScore * 0.10 + si.humidity.score * 0.08 + si.airQuality.score * 0.07 +
         si.lightPollution.score * 0.25 + cloudScore * 0.35 + si.moonBrightness.score * 0.15
        ).toInt().coerceIn(0, 100)
    }
}

private fun factorGrade(score: Int): Pair<String, Color> = when {
    score >= 80 -> "최적" to CyanPrimary
    score >= 65 -> "좋음" to Color(0xFF81C784)
    score >= 50 -> "보통" to ScoreFair
    score >= 35 -> "나쁨" to ScorePoor
    else -> "매우나쁨" to Color(0xFFEF5350)
}

private fun Modifier.scale(scale: Float): Modifier = this.then(
    Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
)
