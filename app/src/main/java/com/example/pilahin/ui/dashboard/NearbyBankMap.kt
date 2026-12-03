package com.example.pilahin.ui.dashboard

import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.pilahin.data.BankSampah
import com.example.pilahin.data.LatLng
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

@Composable
fun NearbyBankMap(
    user: LatLng,
    banks: List<BankSampah>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Dipakai agar peta hanya dipusatkan sekali (geseran pengguna tidak dibatalkan)
    val lastCentered = remember { arrayOfNulls<LatLng>(1) }

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = "PILAHIN-StudentApp/1.0 (kontak: septioparis@gmail.com)"
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)   // geser ke segala arah dan cubit untuk zoom
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
            controller.setZoom(16.0)
            // Supaya menggeser peta tidak menggulung halaman Beranda
            setOnTouchListener { v, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
    }

    // Ikuti lifecycle Activity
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

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()

            // Ketuk area kosong: tutup keterangan yang sedang terbuka
            map.overlays.add(
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        InfoWindow.closeAllInfoWindowsOn(map)
                        return false
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                })
            )

            val bankIcon = pilahinPinDrawable(map.context, 30f)
            banks.forEach { bank ->
                map.overlays.add(
                    Marker(map).apply {
                        position = GeoPoint(bank.location.latitude, bank.location.longitude)
                        title = bank.name
                        icon = bankIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
            }

            val userIcon = googleUserDotDrawable(map.context, 28f)
            val userPoint = GeoPoint(user.latitude, user.longitude)
            map.overlays.add(
                Marker(map).apply {
                    position = userPoint
                    title = "Lokasi Anda"
                    icon = userIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
            )

            // Pusatkan hanya saat pertama kali atau saat lokasi pengguna berubah
            if (lastCentered[0] != user) {
                map.controller.setCenter(userPoint)
                lastCentered[0] = user
            }
            map.invalidate()
        }
    )
}