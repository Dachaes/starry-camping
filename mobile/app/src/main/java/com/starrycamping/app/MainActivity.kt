package com.starrycamping.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.starrycamping.app.ui.screen.AstronomyScreen
import com.starrycamping.app.ui.screen.CampingDetailScreen
import com.starrycamping.app.ui.screen.HomeScreen
import com.starrycamping.app.ui.screen.MapScreen
import com.starrycamping.app.ui.screen.StarIndexScreen
import com.starrycamping.app.ui.theme.*
import com.starrycamping.app.ui.viewmodel.AstronomyViewModel
import com.starrycamping.app.ui.viewmodel.HomeViewModel
import com.starrycamping.app.ui.viewmodel.StarIndexViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val homeViewModel: HomeViewModel by viewModels()
    private val starIndexViewModel: StarIndexViewModel by viewModels()
    private val astronomyViewModel: AstronomyViewModel by viewModels()

    private val locationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    private lateinit var locationCallback: LocationCallback
    private var lastLoadedLocation: android.location.Location? = null

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) startLocationUpdates()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val last = lastLoadedLocation
                if (last != null && last.distanceTo(location) < 500f) return
                lastLoadedLocation = location
                val name = resolveLocationName(location.latitude, location.longitude)
                homeViewModel.loadData(location.latitude, location.longitude, name)
                starIndexViewModel.loadData(location.latitude, location.longitude, name)
                astronomyViewModel.initLocation(location.latitude, location.longitude, name)
            }
        }

        setContent {
            StarCampingTheme {
                StarCampingApp(homeViewModel, starIndexViewModel, astronomyViewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates()
        } else {
            locationPermissionRequest.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    override fun onStop() {
        super.onStop()
        locationClient.removeLocationUpdates(locationCallback)
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .setWaitForAccurateLocation(false)
            .build()
        locationClient.requestLocationUpdates(request, locationCallback, mainLooper)
    }

    @Suppress("DEPRECATION")
    private fun resolveLocationName(lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(this, Locale.KOREAN)
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                listOfNotNull(addr.adminArea, addr.subLocality ?: addr.locality)
                    .joinToString(" ")
                    .ifBlank { "현재 위치" }
            } else "현재 위치"
        } catch (e: Exception) {
            "현재 위치"
        }
    }
}

@Composable
fun StarCampingApp(homeViewModel: HomeViewModel, starIndexViewModel: StarIndexViewModel, astronomyViewModel: AstronomyViewModel) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    var detailCampingId by remember { mutableStateOf<Long?>(null) }

    if (detailCampingId != null) {
        CampingDetailScreen(
            campingId = detailCampingId!!,
            onBack = { detailCampingId = null }
        )
        return
    }

    Scaffold(
        containerColor = NavyDark,
        bottomBar = {
            StarCampingBottomBar(selectedIndex = selectedIndex, onSelect = { selectedIndex = it })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())) {
            when (selectedIndex) {
                0 -> HomeScreen(
                    vm = homeViewModel,
                    onCampingClick = { id -> detailCampingId = id }
                )
                1 -> MapScreen(
                    lat = homeViewModel.state.value.lat,
                    lng = homeViewModel.state.value.lng,
                    onCampingClick = { id -> detailCampingId = id }
                )
                2 -> StarIndexScreen(
                    vm = starIndexViewModel,
                    onCampingClick = { id -> detailCampingId = id }
                )
                3 -> AstronomyScreen(vm = astronomyViewModel)
                4 -> PlaceholderScreen("마이페이지", "👤")
            }
        }
    }
}

@Composable
private fun StarCampingBottomBar(selectedIndex: Int, onSelect: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyCard)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(icon = if (selectedIndex == 0) Icons.Filled.Home else Icons.Outlined.Home, label = "홈", selected = selectedIndex == 0, onClick = { onSelect(0) })
            BottomNavItem(icon = if (selectedIndex == 1) Icons.Filled.Map else Icons.Outlined.Map, label = "지도", selected = selectedIndex == 1, onClick = { onSelect(1) })

            // Center FAB — 별보기지수
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (selectedIndex == 2) CyanPrimary else IndigoPrimary)
                    .clickable { onSelect(2) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "별보기지수", tint = Color.White, modifier = Modifier.size(26.dp))
            }

            BottomNavItem(icon = if (selectedIndex == 3) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome, label = "별자리", selected = selectedIndex == 3, onClick = { onSelect(3) })
            BottomNavItem(icon = if (selectedIndex == 4) Icons.Filled.Person else Icons.Outlined.Person, label = "마이", selected = selectedIndex == 4, onClick = { onSelect(4) })
        }
    }
}

@Composable
private fun BottomNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) CyanPrimary else TextSecondary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, color = if (selected) CyanPrimary else TextSecondary)
    }
}

@Composable
fun PlaceholderScreen(title: String, emoji: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text("준비 중입니다", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}
