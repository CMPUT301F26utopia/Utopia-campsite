
/**
 * Shows one campsite on an OpenStreetMap map, with a pin at its location
 * Opened from the campsite's details screen
 *
 * Uses osmdroid, a View-based map library, wrapped in AndroidView so it works in Compose
 * Map tiles are downloaded from OpenStreetMap, so the map needs an internet connection
 * The user agent osmdroid sends with each tile request is set in UtopiaApplication
 *
 * Outstanding Issues:
 * Campsites created without an address have no coordinates (0, 0), so they show a message instead of a map
 */
package com.example.utopia_campsite.user

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.utopia_campsite.owner.Campsites
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource

/** How far in the map starts; 15 shows the campsite and a few streets around it */
private const val START_ZOOM = 15.0

private val OSM_TILES = XYTileSource(
    "OpenStreetMapStandard", 0, 19, 256, ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors",
    TileSourcePolicy(
        2,
        TileSourcePolicy.FLAG_NO_BULK or
                TileSourcePolicy.FLAG_NO_PREVENTIVE or
                TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL
    )
)
/**
* Checks whether a campsite has a real location to show on the map
* 0, 0 is the default when no address was entered, and values outside the valid range are bad data
*
* @param campsite: the campsite to check
* @return true if the campsite's latitude and longitude can be shown on a map
*/
fun hasMapLocation(campsite: Campsites): Boolean =
    !(campsite.latitude == 0.0 && campsite.longitude == 0.0) &&
            campsite.latitude in -90.0..90.0 &&
            campsite.longitude in -180.0..180.0

/**
 * Shows the campsite on a map, or a message if it has no location
 *
 * @param campsite: the campsite to show
 * @param onBack: called when the back arrow is pressed
 * @param modifier: modifier for the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampsiteMapScreen(
    campsite: Campsites,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(campsite.name.ifBlank { "Campsite" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (hasMapLocation(campsite)) {
            CampsiteMap(
                campsite = campsite,
                modifier = Modifier.padding(innerPadding).fillMaxSize()
            )
        } else {
            Text(
                text = "No location for this campsite",
                modifier = Modifier.padding(innerPadding).padding(16.dp)
            )
        }
    }
}

@Composable
private fun CampsiteMap(campsite: Campsites, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(campsite.id){
        val point = GeoPoint(campsite.latitude, campsite.longitude)
        MapView(context).apply {
            setTileSource(OSM_TILES)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            controller.setZoom(START_ZOOM)
            controller.setCenter(point)
            val pin = Marker(this).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = campsite.name
                snippet= campsite.address
            }
            overlays.add(pin)
            overlays.add(CopyrightOverlay(context)) // "© OpenStreetMap contributors", required by OSM
        }
    }
    DisposableEffect(lifecycleOwner,mapView) {
        val observer = LifecycleEventObserver{ _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }
    AndroidView(factory = {mapView},modifier=modifier)

}