package io.github.ppgerard.mevsme.run.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.ppgerard.mevsme.run.Track
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

/** Open maps, without an account (decision 0006). */
private const val LIGHT = "https://tiles.openfreemap.org/styles/liberty"
private const val DARK = "https://tiles.openfreemap.org/styles/fiord"
/** To show wherever the map shows: the condition for using it. */
const val MAP_CREDIT = "OpenFreeMap © OpenMapTiles · Data from OpenStreetMap"
const val MAP_LICENCE = "https://www.openstreetmap.org/copyright"

/** False where the map cannot run, as in the tests: the route is then drawn without it. */
private val ready by lazy { runCatching { System.loadLibrary("maplibre") }.isSuccess }

/** The library names the app in each request. The server of the map does not need to know it. */
private val quiet by lazy {
    HttpRequestUtil.setOkHttpClient(
        OkHttpClient.Builder().dispatcher(Dispatcher().apply { maxRequestsPerHost = 20 })
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", "MapLibre Native").build()) }.build(),
    )
}

/**
 * The route on a map, or on nothing as long as the map is not there: loading, no internet, or not wanted ([map] false).
 * It keeps [inside] of the edges. [moves]: the fingers move the map.
 */
@Composable
fun RouteMap(track: Track, map: Boolean, inside: PaddingValues, modifier: Modifier, moves: Boolean = false, shown: (Boolean) -> Unit = {}) = Box(modifier) {
    var loaded by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (loaded) 1f else 0f)
    if (alpha < 1f) Route(track, inside, Modifier.matchParentSize())
    if (!map || !ready) return@Box

    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val dark = colors.background.luminance() < 0.5f
    val view = remember {
        MapLibre.getInstance(context)
        quiet
        MapView(context, options(context)).apply { onCreate(null) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(view, lifecycle) {
        var state = Lifecycle.State.CREATED
        val observer = LifecycleEventObserver { _, event ->
            when (event) { Lifecycle.Event.ON_START -> view.onStart(); Lifecycle.Event.ON_RESUME -> view.onResume(); Lifecycle.Event.ON_PAUSE -> view.onPause(); Lifecycle.Event.ON_STOP -> view.onStop(); else -> {} }
            state = event.targetState
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (state >= Lifecycle.State.RESUMED) view.onPause()
            if (state >= Lifecycle.State.STARTED) view.onStop()
            view.onDestroy()
        }
    }
    DisposableEffect(view, track, dark) {
        view.getMapAsync { map ->
            map.uiSettings.setAllGesturesEnabled(moves)
            map.uiSettings.isRotateGesturesEnabled = false // north stays up
            map.uiSettings.isTiltGesturesEnabled = false
            val edges = with(density) { listOf(inside.calculateStartPadding(LayoutDirection.Ltr), inside.calculateTopPadding(), inside.calculateEndPadding(LayoutDirection.Ltr), inside.calculateBottomPadding()).map { it.roundToPx() } }
            view.doOnLayout { map.frame(track, edges) }
            val ink = Ink(density.density, colors.primary.toArgb(), colors.surfaceContainerLow.toArgb(), colors.onSurface.toArgb())
            map.setStyle(style(track, if (dark) DARK else LIGHT, ink)) { loaded = true; shown(true) }
        }
        onDispose {}
    }
    AndroidView({ view }, Modifier.matchParentSize().alpha(alpha).clearAndSetSemantics {}) { it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
}

private fun options(context: Context) = MapLibreMapOptions.createFromAttributes(context).textureMode(true).logoEnabled(false).attributionEnabled(false).compassEnabled(false)

/** The whole route, between the edges. A very short one does not fill the screen with one street. */
private fun MapLibreMap.frame(track: Track, edges: List<Int>) {
    val known = track.points.filter { it.lat != null && it.lon != null }
    val (left, top, right, bottom) = edges
    setMaxZoomPreference(17.0)
    moveCamera(CameraUpdateFactory.newLatLngBounds(LatLngBounds.from(known.maxOf { it.lat!! } + LEAST, known.maxOf { it.lon!! } + LEAST, known.minOf { it.lat!! } - LEAST, known.minOf { it.lon!! } - LEAST), left, top, right, bottom))
}
private const val LEAST = 0.0004 // degrees: some 40 m

private class Ink(val density: Float, val line: Int, val paper: Int, val text: Int)

/** The map with, over it, the route, a number each kilometre, a circle at the start and a square at the end. */
private fun style(track: Track, map: String, ink: Ink): Style.Builder {
    val known = track.points.filter { it.lat != null && it.lon != null }
    fun point(name: String, lat: Double, lon: Double) = """{"type":"Feature","properties":{"image":"$name"},"geometry":{"type":"Point","coordinates":[$lon,$lat]}}"""
    fun all(points: List<String>) = """{"type":"FeatureCollection","features":[${points.joinToString(",")}]}"""
    val kilometres = (1..(known.last().metres / 1000).toInt()).mapNotNull { km -> known.firstOrNull { it.metres >= km * 1000.0 }?.let { km to it } }
    val line = known.joinToString(",", """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[""", "]}}") { "[${it.lon},${it.lat}]" }
    fun stroke(name: String, color: Int, width: Float) = LineLayer(name, "route").withProperties(lineColor(color), lineWidth(width), lineCap("round"), lineJoin("round"))
    return Style.Builder().fromUri(map)
        .withSource(GeoJsonSource("route", line))
        .withSource(GeoJsonSource("kilometres", all(kilometres.map { (km, at) -> point("km$km", at.lat!!, at.lon!!) })))
        .withSource(GeoJsonSource("ends", all(listOf(point("end", known.last().lat!!, known.last().lon!!), point("start", known.first().lat!!, known.first().lon!!)))))
        .withLayer(stroke("edge", ink.paper, 8f))
        .withLayer(stroke("line", ink.line, 4.5f))
        // The numbers that would overlap wait for a closer view.
        .withLayer(SymbolLayer("numbers", "kilometres").withProperties(iconImage(Expression.get("image"))))
        .withLayer(SymbolLayer("marks", "ends").withProperties(iconImage(Expression.get("image")), iconAllowOverlap(true)))
        .withImage("start", start(ink)).withImage("end", end(ink))
        .apply { kilometres.forEach { (km, _) -> withImage("km$km", number("$km", ink)) } }
}

private fun draw(side: Float, ink: Ink, draw: Canvas.(Paint, Float) -> Unit): Bitmap {
    val pixels = (side * ink.density).toInt()
    return Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888).also { it.density = (160 * ink.density).toInt(); Canvas(it).draw(Paint(Paint.ANTI_ALIAS_FLAG), pixels / side) }
}

private fun number(text: String, ink: Ink) = draw(22f, ink) { paint, dp ->
    val middle = 11 * dp
    drawCircle(middle, middle, 11 * dp, paint.apply { color = ink.line })
    drawCircle(middle, middle, 9.5f * dp, paint.apply { color = ink.paper })
    paint.apply { color = ink.text; textSize = 12 * dp; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    drawText(text, middle, middle - (paint.ascent() + paint.descent()) / 2, paint)
}

private fun start(ink: Ink) = draw(18f, ink) { paint, dp ->
    drawCircle(9 * dp, 9 * dp, 9 * dp, paint.apply { color = ink.paper })
    drawCircle(9 * dp, 9 * dp, 7 * dp, paint.apply { color = ink.text })
    drawCircle(9 * dp, 9 * dp, 3.5f * dp, paint.apply { color = ink.paper })
}

private fun end(ink: Ink) = draw(17f, ink) { paint, dp ->
    drawRect(0f, 0f, 17 * dp, 17 * dp, paint.apply { color = ink.paper })
    drawRect(2.5f * dp, 2.5f * dp, 14.5f * dp, 14.5f * dp, paint.apply { color = ink.text })
}
