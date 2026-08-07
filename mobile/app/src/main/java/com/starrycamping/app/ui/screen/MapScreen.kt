package com.starrycamping.app.ui.screen

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.starrycamping.app.data.model.CampingDetail
import com.starrycamping.app.data.model.CampingListItem
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.MapViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.TilesOverlay
import kotlin.math.*

@Composable
fun MapScreen(
    lat: Double,
    lng: Double,
    onCampingClick: (Long) -> Unit = {},
    vm: MapViewModel = viewModel()
) {
    val state by vm.state.collectAsState()
    val ctx = LocalContext.current
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }
    val lpOverlayRef = remember { mutableStateOf<TilesOverlay?>(null) }
    var selectedCamping by remember { mutableStateOf<CampingDetail?>(null) }

    LaunchedEffect(lat, lng) {
        if (lat != 0.0 && lng != 0.0) vm.loadData(lat, lng)
    }

    Box(modifier = Modifier.fillMaxSize().background(NavyDark)) {

        // ── 지도 ──────────────────────────────────────────────────────────
        val markers = state.filteredMarkers
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                Configuration.getInstance().userAgentValue = context.packageName
                MapView(context).apply {
                    setTileSource(darkMapTileSource)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    controller.setZoom(7.0)
                    controller.setCenter(GeoPoint(36.5, 127.8))

                    // 빛공해 오버레이 (베이스 맵 위에 반투명 PNG 타일)
                    val lpProvider = MapTileProviderBasic(context, lightPollutionTileSource)
                    val lpOverlay = TilesOverlay(lpProvider, context).apply {
                        loadingBackgroundColor = android.graphics.Color.TRANSPARENT
                        loadingLineColor = android.graphics.Color.TRANSPARENT
                    }
                    overlays.add(lpOverlay)
                    lpOverlayRef.value = lpOverlay

                    mapViewRef.value = this
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                // 빛공해 오버레이 복원 (마커보다 아래 레이어)
                lpOverlayRef.value?.let { mapView.overlays.add(it) }

                // 지도 탭 → 팝업 닫기
                mapView.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        selectedCamping = null
                        return false
                    }
                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                }))

                // 캠핑장 마커
                markers.forEach { detail ->
                    val cx = detail.mapX ?: return@forEach
                    val cy = detail.mapY ?: return@forEach
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(cy, cx)
                        title = detail.name
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = makeCampingMarkerDrawable(ctx, detail.facilityDivNm)
                        setOnMarkerClickListener { _, _ ->
                            selectedCamping = detail
                            true
                        }
                        infoWindow = null
                    }
                    mapView.overlays.add(marker)
                }

                // 내 위치 마커
                if (lat != 0.0 && lng != 0.0) {
                    val myMarker = Marker(mapView).apply {
                        position = GeoPoint(lat, lng)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = makeMyLocationDrawable(ctx)
                        infoWindow = null
                        setOnMarkerClickListener { _, _ -> true }
                    }
                    mapView.overlays.add(myMarker)
                }

                mapView.invalidate()
            }
        )

        // ── 상단 오버레이 ──────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Surface(
                color = NavyCard.copy(alpha = 0.95f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("캠핑장 이름 또는 지역을 검색하세요", fontSize = 13.sp, color = TextMuted, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.Tune, contentDescription = "필터", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            FilterChipRow(selectedFilter = state.selectedFilter, onSelect = { vm.setFilter(it) })
        }

        // ── 우측 버튼 ─────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 120.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapIconButton(icon = Icons.Outlined.Layers, label = "레이어", onClick = {})
            MapIconButton(
                icon = Icons.Outlined.MyLocation,
                label = "내 위치",
                onClick = { mapViewRef.value?.controller?.animateTo(GeoPoint(lat, lng), 12.0, 800L) }
            )
        }

        // ── 줌 버튼 ───────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 280.dp, end = 12.dp)
        ) {
            Surface(color = NavyCard.copy(alpha = 0.95f), shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clickable { mapViewRef.value?.controller?.zoomIn() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "확대", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
            HorizontalDivider(color = NavyBorder, thickness = 1.dp, modifier = Modifier.width(42.dp))
            Surface(color = NavyCard.copy(alpha = 0.95f), shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clickable { mapViewRef.value?.controller?.zoomOut() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "축소", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // ── 마커 클릭 팝업 ────────────────────────────────────────────────
        selectedCamping?.let { camping ->
            CampingPreviewPopup(
                camping = camping,
                starScore = state.starScores[camping.id],
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 210.dp),
                onDismiss = { selectedCamping = null },
                onDetailClick = {
                    onCampingClick(camping.id)
                    selectedCamping = null
                }
            )
        }

        // ── 하단 캠핑장 패널 ──────────────────────────────────────────────
        BottomCampingPanel(
            campings = state.filteredNearbyCampings,
            images = state.nearbyImages,
            userLat = lat,
            userLng = lng,
            onCampingClick = onCampingClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// ─── 지도 타일 소스 ───────────────────────────────────────────────────────────

// 베이스: CartoDB Dark (레이블 없음 - 마커/오버레이가 잘 보이도록)
private val darkMapTileSource = object : XYTileSource(
    "CartoDB_Dark", 0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_nolabels/",
        "https://b.basemaps.cartocdn.com/dark_nolabels/",
        "https://c.basemaps.cartocdn.com/dark_nolabels/"
    )
) {}

// 오버레이: 백엔드 빛공해 타일 (Bortle 기반 색상, 반투명)
private val lightPollutionTileSource = object : XYTileSource(
    "LightPollution", 5, 12, 256, "",
    arrayOf("http://10.0.2.2:8080/api/v1/light-pollution/tile/")
) {}

// ─── 필터 칩 ──────────────────────────────────────────────────────────────────

private val FILTER_ITEMS = listOf(
    Triple("전체", null, Icons.Outlined.Map),
    Triple("텐트캠핑", "일반야영장", Icons.Outlined.NightShelter),
    Triple("오토캠핑", "자동차야영장", Icons.Outlined.NightShelter),
    Triple("글램핑", "글램핑", Icons.Outlined.AutoAwesome),
    Triple("카라반", "카라반", Icons.Filled.AirportShuttle),
    Triple("차박", "차박", Icons.Outlined.NightShelter)
)

@Composable
private fun FilterChipRow(selectedFilter: String?, onSelect: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(FILTER_ITEMS) { _, (label, key, icon) ->
            val selected = selectedFilter == key
            Surface(
                onClick = { onSelect(if (selected) null else key) },
                color = if (selected) filterChipColor(key) else NavyCard.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                border = if (selected) null else BorderStroke(1.dp, NavyBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        label,
                        fontSize = 12.sp,
                        color = if (selected) Color.White else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

private fun filterChipColor(key: String?): Color = when (key) {
    "일반야영장" -> Color(0xFF2E7D32)
    "자동차야영장" -> Color(0xFF1565C0)
    "글램핑" -> Color(0xFFE65100)
    "카라반" -> Color(0xFF4A148C)
    "차박" -> Color(0xFF546E7A)
    else -> Color(0xFF37474F)
}

// ─── 우측 아이콘 버튼 ─────────────────────────────────────────────────────────

@Composable
private fun MapIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = NavyCard.copy(alpha = 0.95f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = TextPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, fontSize = 9.sp, color = TextSecondary)
        }
    }
}

// ─── 마커 클릭 팝업 ──────────────────────────────────────────────────────────

@Composable
private fun CampingPreviewPopup(
    camping: CampingDetail,
    onDismiss: () -> Unit,
    onDetailClick: () -> Unit,
    starScore: Pair<Double, String>? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NavyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NavyBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            // 썸네일
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavySurface)
            ) {
                val imgUrl = camping.firstImageUrl?.takeIf { it.isNotBlank() }
                    ?: camping.thumbnailUrl?.takeIf { it.isNotBlank() }
                if (imgUrl != null) {
                    AsyncImage(
                        model = imgUrl,
                        contentDescription = camping.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("🏕", fontSize = 28.sp)
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    camping.name ?: "캠핑장",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                val region = listOfNotNull(camping.doNm, camping.sigunguNm).joinToString(" ").ifBlank { camping.addr1 ?: "" }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(region, fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!camping.facilityDivNm.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Surface(color = IndigoPrimary.copy(alpha = 0.3f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            camping.facilityDivNm,
                            fontSize = 10.sp, color = CyanLight,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (starScore != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLight, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "별자리 ${starScore.first.toInt()}점 · ${starScore.second}",
                            fontSize = 11.sp, color = CyanLight
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onDetailClick,
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("자세히 보기", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // 닫기
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp).align(Alignment.Top)) {
                Icon(Icons.Filled.Close, contentDescription = "닫기", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ─── 하단 캠핑장 패널 ─────────────────────────────────────────────────────────

@Composable
private fun BottomCampingPanel(
    campings: List<CampingListItem>,
    images: Map<Long, String>,
    userLat: Double,
    userLng: Double,
    onCampingClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isCollapsed by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }

    Surface(
        color = NavyCard.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NavyBorder)
                    .align(Alignment.CenterHorizontally)
            )
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("추천 캠핑장", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.width(6.dp))
                Surface(color = IndigoPrimary, shape = CircleShape) {
                    Text(
                        "${campings.size}",
                        fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(NavySurface)
                        .clickable { isCollapsed = !isCollapsed },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Filled.Add else Icons.Filled.Remove,
                        contentDescription = if (isCollapsed) "펼치기" else "접기",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    if (!isCollapsed && showAll) "접기 >" else "더보기 >",
                    fontSize = 12.sp,
                    color = CyanPrimary,
                    modifier = Modifier.clickable {
                        if (isCollapsed) {
                            isCollapsed = false
                        } else {
                            showAll = !showAll
                        }
                    }
                )
            }

            if (!isCollapsed) {
                if (campings.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("주변 캠핑장을 불러오는 중...", fontSize = 13.sp, color = TextSecondary)
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(if (showAll) campings else campings.take(15)) { idx, camping ->
                            MapCampingCard(
                                camping = camping,
                                imageUrl = images[camping.id] ?: camping.thumbnailUrl,
                                idx = idx,
                                userLat = userLat,
                                userLng = userLng,
                                onClick = { onCampingClick(camping.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapCampingCard(
    camping: CampingListItem,
    imageUrl: String?,
    idx: Int,
    userLat: Double,
    userLng: Double,
    onClick: () -> Unit
) {
    val (badgeLabel, badgeColor) = mapBadge(idx, camping.facilityDivNm)
    val distKm = mapDistKm(userLat, userLng, camping.mapX, camping.mapY)
    val distText = if (distKm > 0) "%.0fkm".format(distKm) else "--"
    val region = listOfNotNull(camping.doNm, camping.sigunguNm).joinToString(" ").ifBlank { "--" }

    Surface(
        color = NavySurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(155.dp).clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(NavyDark)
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
                        badgeLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = Color(0xFF1B5E20),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.padding(6.dp).align(Alignment.TopEnd)
                ) {
                    Text(
                        distText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
                Text(
                    camping.name,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = TextPrimary, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, lineHeight = 16.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(region, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun mapBadge(idx: Int, facilityDivNm: String?): Pair<String, Color> = when {
    facilityDivNm?.contains("카라반", ignoreCase = true) == true -> "카라반" to Color(0xFF3949AB)
    facilityDivNm?.contains("글램핑", ignoreCase = true) == true -> "글램핑" to Color(0xFFE65100)
    facilityDivNm?.contains("자동차", ignoreCase = true) == true -> "오토캠핑" to Color(0xFF1565C0)
    idx == 0 -> "BEST" to Color(0xFF2E7D32)
    else -> "캠핑" to Color(0xFF37474F)
}

private fun mapDistKm(userLat: Double, userLng: Double, mapX: Double?, mapY: Double?): Double {
    if (mapX == null || mapY == null || mapX == 0.0 || mapY == 0.0) return 0.0
    val dLat = Math.toRadians(mapY - userLat)
    val dLng = Math.toRadians(mapX - userLng)
    val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(userLat)) * cos(Math.toRadians(mapY)) * sin(dLng / 2).pow(2.0)
    return 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
}

// ─── 마커 드로어블 ────────────────────────────────────────────────────────────

private fun makeCampingMarkerDrawable(context: android.content.Context, facilityDivNm: String?): BitmapDrawable {
    val size = 72
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val bgColor = when {
        facilityDivNm?.contains("일반야영장", ignoreCase = true) == true -> Color(0xFF2E7D32)
        facilityDivNm?.contains("자동차야영장", ignoreCase = true) == true -> Color(0xFF1565C0)
        facilityDivNm?.contains("글램핑", ignoreCase = true) == true -> Color(0xFFE65100)
        facilityDivNm?.contains("카라반", ignoreCase = true) == true -> Color(0xFF4A148C)
        else -> Color(0xFF37474F)
    }.toArgb()

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.FILL
    }
    val r = size / 2f
    canvas.drawCircle(r, r, r - 2, paint)

    paint.color = android.graphics.Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 3f
    canvas.drawCircle(r, r, r - 2, paint)

    val emoji = when {
        facilityDivNm?.contains("일반야영장", ignoreCase = true) == true -> "⛺"
        facilityDivNm?.contains("자동차야영장", ignoreCase = true) == true -> "🚗"
        facilityDivNm?.contains("글램핑", ignoreCase = true) == true -> "🏕"
        facilityDivNm?.contains("카라반", ignoreCase = true) == true -> "🚐"
        else -> "🏕"
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size * 0.42f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(emoji, r, r - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun makeMyLocationDrawable(context: android.content.Context): BitmapDrawable {
    val size = 48
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val r = size / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // 외곽 반투명 원
    paint.color = Color(0x440D9EE8).toArgb()
    paint.style = Paint.Style.FILL
    canvas.drawCircle(r, r, r - 1, paint)

    // 흰 테두리
    paint.color = android.graphics.Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 3f
    canvas.drawCircle(r, r, r * 0.5f, paint)

    // 내부 파란 원
    paint.color = Color(0xFF1E88E5).toArgb()
    paint.style = Paint.Style.FILL
    canvas.drawCircle(r, r, r * 0.45f, paint)

    return BitmapDrawable(context.resources, bitmap)
}
