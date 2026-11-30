package com.example.pilahin.ui.pickup

import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.pilahin.data.LatLng
import com.example.pilahin.ui.dashboard.findActivity
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.TextDark
import java.io.File
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView

/**
 * Peta interaktif untuk memilih titik jemput: geser, cubit untuk zoom, tombol + dan -,
 * dengan pin tetap di tengah. Titik pin dilaporkan lewat [onCenterChanged] setelah peta berhenti digeser.
 * Setiap [recenterKey] bertambah, peta dipusatkan lagi ke [initial].
 */
@Composable
fun PickupMapPicker(
    initial: LatLng,
    recenterKey: Int,
    onCenterChanged: (Double, Double) -> Unit,
    onMyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestCallback = rememberUpdatedState(onCenterChanged)

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = "PILAHIN-StudentApp/1.0 (kontak: septioparis@gmail.com)"
            osmdroidBasePath = File(context.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 20.0
            controller.setZoom(17.0)
            controller.setCenter(GeoPoint(initial.latitude, initial.longitude))
            // Supaya menggeser peta tidak menggulung halaman form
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

        val listener = DelayedMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                val c = mapView.mapCenter
                latestCallback.value(c.latitude, c.longitude)
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean {
                val c = mapView.mapCenter
                latestCallback.value(c.latitude, c.longitude)
                return false
            }
        }, 600L)
        mapView.addMapListener(listener)

        onDispose {
            mapView.removeMapListener(listener)
            owner?.lifecycle?.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(recenterKey) {
        if (recenterKey > 0) {
            mapView.controller.animateTo(GeoPoint(initial.latitude, initial.longitude), 17.0, 500L)
        }
    }

    Box(modifier = modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        // Pin tetap di tengah; ujung bawah pin tepat di titik pusat peta
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 40.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = "Titik jemput",
                tint = Color(0xFFE53935),
                modifier = Modifier.size(40.dp)
            )
        }

        Text(
            text = "Geser peta untuk memilih titik jemput",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerFab(Icons.Rounded.Add, "Perbesar") { mapView.controller.zoomIn() }
            PickerFab(Icons.Rounded.Remove, "Perkecil") { mapView.controller.zoomOut() }
            PickerFab(Icons.Rounded.MyLocation, "Lokasi saya", onMyLocation)
        }
    }
}

@Composable
private fun PickerFab(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, description, tint = GreenDark, modifier = Modifier.size(22.dp))
        }
    }
}