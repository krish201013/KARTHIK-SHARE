package com.karthik.share

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {

    private val vm: KarthikShareViewModel by viewModels()

    private var locationGranted = false
    private val requestLocation = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        locationGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locationGranted) {
            maybeAskNotifications()
            vm.setSharing(true)
        }
    }
    private val requestNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        locationGranted = hasLocationPermission()

        setContent {
            var granted by remember { mutableStateOf(locationGranted) }
            var screen by remember { mutableStateOf<KarthikScreen>(KarthikScreen.Home) }
            var selfPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }

            LaunchedEffect(Unit) {
                granted = hasLocationPermission()
            }
            LaunchedEffect(granted) {
                if (granted) {
                    try {
                        val client = LocationServices.getFusedLocationProviderClient(this@MainActivity)
                        val loc = client.lastLocation.await()
                        if (loc != null) selfPoint = loc.latitude to loc.longitude
                    } catch (e: Exception) {
                        // permission race or no fix yet; the map just centers on India
                    }
                }
            }

            MaterialTheme {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                    label = "screen",
                    modifier = Modifier.fillMaxSize()
                ) { s ->
                    when (s) {
                        is KarthikScreen.Home -> KarthikHomeScreen(
                            vm = vm,
                            locationPermissionGranted = granted,
                            onRequestPermission = { requestLocationPermission() },
                            onOpenTrack = { code, name ->
                                vm.startTracking(code, name)
                                screen = KarthikScreen.Track
                            }
                        )
                        is KarthikScreen.Track -> KarthikTrackScreen(
                            vm = vm,
                            selfPoint = selfPoint,
                            onBack = {
                                vm.stopTracking()
                                screen = KarthikScreen.Home
                            }
                        )
                    }
                }
            }

            LaunchedEffect(locationGranted) { granted = locationGranted }
        }
    }

    override fun onResume() {
        super.onResume()
        locationGranted = hasLocationPermission()
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationPermission() {
        requestLocation.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    private fun maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

sealed class KarthikScreen {
    data object Home : KarthikScreen()
    data object Track : KarthikScreen()
}
