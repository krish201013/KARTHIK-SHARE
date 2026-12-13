package com.karthik.share

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KarthikTrackScreen(
    vm: KarthikShareViewModel,
    selfPoint: Pair<Double, Double>?,
    onBack: () -> Unit
) {
    val live by vm.trackedLive.collectAsState()
    val name = vm.trackedName.ifBlank { live?.name?.ifBlank { null } ?: vm.trackedCode.orEmpty() }
    val otherPoint = live?.let { it.lat to it.lng }
    val fresh = live?.isFresh == true

    Box(Modifier.fillMaxSize()) {
        KarthikMap(
            selfPoint = selfPoint,
            selfColor = KarthikViolet.toArgb(),
            otherPoint = otherPoint,
            otherColor = KarthikTeal.toArgb(),
            followOther = fresh,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .karthikGlassCard(16.dp, Color.White)
                        .pointerInput(Unit) { detectTapGestures { onBack() } }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    BasicText("\u2190 Back", style = karthikType(14, Color.White, FontWeight.Medium))
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f))
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .karthikGlassCard(26.dp, if (fresh) KarthikTeal else KarthikDanger)
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KarthikPulsePin(if (fresh) KarthikTeal else Color(0xFF8A8FA3), 12.dp, fresh)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(name, style = karthikType(18, Color.White, FontWeight.Bold))
                        BasicText(
                            when {
                                live == null -> "Waiting for their location\u2026"
                                fresh -> "Live \u00B7 updated " + relativeTime(live!!.updatedAt)
                                else -> "Not sharing right now"
                            },
                            style = karthikType(13, if (fresh) KarthikTeal else Color.White.copy(alpha = 0.6f))
                        )
                    }
                }
                if (!fresh && live != null) {
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        "Last known location shown \u00B7 updated " + relativeTime(live!!.updatedAt),
                        style = karthikType(12, Color.White.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

private fun relativeTime(at: Long): String {
    val diff = System.currentTimeMillis() - at
    return when {
        diff < 10_000 -> "just now"
        diff < 60_000 -> "${diff / 1000}s ago"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        else -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(at))
    }
}
