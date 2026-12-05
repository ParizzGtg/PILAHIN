package com.example.pilahin.ui.dashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.pilahin.data.BankSampah
import com.example.pilahin.data.LatLng
import com.example.pilahin.ui.common.CardBorderStroke
import com.example.pilahin.ui.theme.BlobGreen
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.io.File
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.infowindow.InfoWindow

private fun distanceMeters(a: LatLng, b: LatLng): Float {
    val result = FloatArray(1)
    Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, result)
    return result[0]
}

/** Buka petunjuk arah ke bank sampah di Google Maps (atau browser kalau aplikasinya tidak ada). */
private fun openRoute(context: Context, bank: BankSampah) {
    val lat = bank.location.latitude
    val lng = bank.location.longitude
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi peta di HP ini", Toast.LENGTH_SHORT).show()
    }
}

private fun formatDistance(meters: Float): String =
    if (meters < 1000f) "${meters.toInt()} m"
    else "%.1f km".format(meters / 1000f).replace('.', ',')

@Composable
fun FullMapScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit,
    /** true = hanya bank sampah unit/sektoral (untuk warga yang bukan nasabah Pusat) */
    unitOnly: Boolean = false
) {
    val state by viewModel.uiState.collectAsState()
    val user = state.userLocation
    val context = LocalContext.current

    if (user == null) {
        NoLocationPlaceholder(onBack)
        return
    }

    val mapView = remember {
        Configuration.getInstance().apply {
            // Sama dengan yang dipakai di NearbyBankMap.kt
            userAgentValue = "PILAHIN-StudentApp/1.0 (kontak: septioparis@gmail.com)"
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)   // cubit untuk zoom, geser bebas
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(user.latitude, user.longitude))
        }
    }

    DisposableEffect(mapView) {
        val owner = context.findActivity() as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        mapView.onResume()
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val sortedBanks = remember(state.banks, user, unitOnly) {
        state.banks
            .filter { !unitOnly || it.isUnitOrSektoral }
            .map { it to distanceMeters(user, it.location) }
            .sortedBy { it.second }
    }

    fun flyTo(point: LatLng, zoom: Double) {
        mapView.controller.animateTo(GeoPoint(point.latitude, point.longitude), zoom, 700L)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                map.overlays.clear()

                // Ketuk di mana saja pada peta: tutup keterangan yang sedang terbuka.
                // Ditaruh paling bawah, jadi ketukan pada pin tetap ditangani pin lebih dulu.
                map.overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            InfoWindow.closeAllInfoWindowsOn(map)
                            return false
                        }

                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                    })
                )

                val bankIcon = pilahinPinDrawable(map.context, 36f)
                state.banks.filter { !unitOnly || it.isUnitOrSektoral }.forEach { bank ->
                    map.overlays.add(
                        Marker(map).apply {
                            position = GeoPoint(bank.location.latitude, bank.location.longitude)
                            title = bank.name
                            snippet = bank.address
                            icon = bankIcon
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        }
                    )
                }

                val userIcon = googleUserDotDrawable(map.context, 32f)
                map.overlays.add(
                    Marker(map).apply {
                        position = GeoPoint(user.latitude, user.longitude)
                        title = "Lokasi Anda"
                        icon = userIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                )
                map.invalidate()
            }
        )

        // Tombol kembali
        MapFab(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = "Kembali",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
        )

        // Judul
        Text(
            text = "Bank Sampah Terdekat",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 22.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )

        // Zoom dan lokasi saya
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapFab(Icons.Rounded.Add, "Perbesar", { mapView.controller.zoomIn() })
            MapFab(Icons.Rounded.Remove, "Perkecil", { mapView.controller.zoomOut() })
            MapFab(Icons.Rounded.MyLocation, "Lokasi saya", { flyTo(user, 17.0) })
        }

        // Daftar bank terdekat
        if (sortedBanks.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedBanks, key = { it.first.id }) { (bank, distance) ->
                    BankCard(
                        bank = bank,
                        distance = formatDistance(distance),
                        onClick = { flyTo(bank.location, 18.0) },
                        onRoute = { openRoute(context, bank) }
                    )
                }
            }
        } else {
            // Sedang mencari, atau tidak ada bank sampah / gagal dimuat
            BankStatusCard(
                loading = state.banksLoading,
                message = if (unitOnly && state.banks.isNotEmpty())
                    "Belum ada bank sampah unit/sektoral di sekitar Anda"
                else state.bankMessage,
                onRetry = { viewModel.retryBanks() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun MapFab(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = GreenDark,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun BankCard(
    bank: BankSampah,
    distance: String,
    onClick: () -> Unit,
    onRoute: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(270.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = CardBorderStroke,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(BlobGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = GreenPrimary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    bank.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("$distance dari Anda", fontSize = 12.sp, color = TextMuted)
                bank.address?.let {
                    Text(
                        it,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Jenis bank sampah + sumber data (wajib dicantumkan untuk data OpenStreetMap)
                val sumber = if (bank.source == "openstreetmap") "Sumber: © OpenStreetMap contributors"
                else "Sumber: tim PILAHIN"
                Text(
                    if (bank.typeLabel.isNotBlank()) "${bank.typeLabel} · $sumber" else sumber,
                    fontSize = 10.sp,
                    color = GreenPrimary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            // Tombol rute: buka petunjuk arah di Google Maps
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GreenPrimary)
                    .clickable(onClick = onRoute),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Directions, "Rute", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun BankStatusCard(
    loading: Boolean,
    message: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!loading && message == null) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = CardBorderStroke,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = GreenPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Mencari bank sampah terdekat…", fontSize = 13.sp, color = TextDark)
            } else {
                Text(
                    message.orEmpty(),
                    fontSize = 13.sp,
                    color = TextDark,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Coba lagi",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun NoLocationPlaceholder(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlobGreen)
    ) {
        MapFab(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = "Kembali",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Lokasi belum tersedia", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Kembali ke Beranda lalu aktifkan lokasi agar peta bisa ditampilkan.",
                fontSize = 13.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}