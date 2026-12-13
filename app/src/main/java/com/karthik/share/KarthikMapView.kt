package com.karthik.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

private var osmConfigured = false

private fun ensureOsmConfigured(ctx: Context) {
    if (osmConfigured) return
    Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osm_prefs", Context.MODE_PRIVATE))
    Configuration.getInstance().userAgentValue = ctx.packageName
    osmConfigured = true
}

/** A glowing dot overlay drawn directly on the map canvas — cheaper than a marker view per frame. */
private class KarthikDotOverlay(var point: GeoPoint?, var colorArgb: Int) : Overlay() {
    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        val p = point ?: return
        if (shadow) return
        val proj = mapView.projection
        val screen = proj.toPixels(p, null)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            alpha = 70
        }
        canvas.drawCircle(screen.x.toFloat(), screen.y.toFloat(), 46f, glow)
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }
        canvas.drawCircle(screen.x.toFloat(), screen.y.toFloat(), 16f, core)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(screen.x.toFloat(), screen.y.toFloat(), 16f, ring)
    }
}

@Composable
fun KarthikMap(
    selfPoint: Pair<Double, Double>?,
    selfColor: Int,
    otherPoint: Pair<Double, Double>?,
    otherColor: Int,
    followOther: Boolean,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    ensureOsmConfigured(ctx)

    val selfOverlay = remember { KarthikDotOverlay(null, selfColor) }
    val otherOverlay = remember { KarthikDotOverlay(null, otherColor) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { c ->
            MapView(c).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(15.0)
                controller.setCenter(GeoPoint(20.5937, 78.9629))
                overlays.add(selfOverlay)
                overlays.add(otherOverlay)
            }
        },
        update = { map ->
            selfOverlay.point = selfPoint?.let { GeoPoint(it.first, it.second) }
            otherOverlay.point = otherPoint?.let { GeoPoint(it.first, it.second) }
            val target = if (followOther) otherPoint else (otherPoint ?: selfPoint)
            if (target != null) {
                map.controller.animateTo(GeoPoint(target.first, target.second))
            }
            map.invalidate()
        }
    )

}
