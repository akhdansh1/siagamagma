package id.siagamagma.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.util.formatIsoLocal
import id.siagamagma.data.Volcano
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.LevelDot
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.util.LatLon
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

/** Peta OpenStreetMap via osmdroid (open source), pengganti Google Maps. */
@Composable
fun MapScreen(vm: SiagaViewModel, onOpenVolcano: (String) -> Unit) {
    val state by vm.volcanoes.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            minZoomLevel = 4.0
            controller.setZoom(5.0)
            controller.setCenter(GeoPoint(-2.5, 118.0))
        }
    }

    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            mapView.onDetach()
        }
    }

    val volcanoes = state.value?.data.orEmpty()

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map -> renderMarkers(map, volcanoes, location, onOpenVolcano) },
        )
        Column(
            Modifier.align(Alignment.TopCenter).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DataNotice(state.value?.meta)
        }
        Legend(
            source = state.value?.meta?.source,
            updatedAt = state.value?.meta?.fetchedAt?.let(::formatIsoLocal),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 12.dp, bottom = 28.dp),
        )
    }
}

private fun renderMarkers(map: MapView, volcanoes: List<Volcano>, user: LatLon?, onOpen: (String) -> Unit) {
    map.overlays.clear()
    map.overlays.add(CopyrightOverlay(map.context)) // atribusi "© OpenStreetMap contributors"
    volcanoes.forEach { v ->
        val lat = v.latitude ?: return@forEach
        val lon = v.longitude ?: return@forEach
        map.overlays.add(Marker(map).apply {
            position = GeoPoint(lat, lon)
            title = v.name
            snippet = v.status
            icon = dot(map.context, levelColor(v.level).toArgb(), 20)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setOnMarkerClickListener { _, _ -> onOpen(v.code); true }
        })
    }
    if (user != null) {
        map.overlays.add(Marker(map).apply {
            position = GeoPoint(user.lat, user.lon)
            title = "Anda di sini"
            icon = dot(map.context, 0xFF1C7ED6.toInt(), 16)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        })
    }
    map.invalidate()
}

private fun dot(context: Context, color: Int, sizeDp: Int): Drawable {
    val px = (sizeDp * context.resources.displayMetrics.density).toInt()
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val r = px / 2f
    c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.WHITE })
    c.drawCircle(r, r, r * 0.72f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    return BitmapDrawable(context.resources, bmp)
}

@Composable
private fun Legend(source: String?, updatedAt: String?, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(1 to "Normal", 2 to "Waspada", 3 to "Siaga", 4 to "Awas").forEach { (lvl, name) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LevelDot(lvl, size = 10)
                    Spacer(Modifier.width(5.dp))
                    Text(name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text("Sumber: ${source ?: "-"}", style = MaterialTheme.typography.labelSmall, color = Basalt)
        // Ketentuan Teknis 8.1: waktu pembaruan wajib tampil di setiap tampilan informasi kebencanaan
        updatedAt?.let {
            Text("Diperbarui $it", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Bukan kanal peringatan resmi PVMBG", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
