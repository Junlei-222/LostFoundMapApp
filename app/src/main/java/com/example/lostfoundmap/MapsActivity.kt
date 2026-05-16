package com.example.lostfoundmap

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.lostfoundmap.models.TodoItem
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.view.DefaultClusterRenderer

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var googleMap: GoogleMap
    private lateinit var clusterManager: ClusterManager<MapItem>
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var itemsList = mutableListOf<TodoItem>()
    private var userLat: Double? = null
    private var userLng: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)

        itemsList = intent.getParcelableArrayListExtra("ITEMS_LIST") ?: mutableListOf()
        userLat = intent.getDoubleExtra("USER_LAT", 0.0).takeIf { it != 0.0 }
        userLng = intent.getDoubleExtra("USER_LNG", 0.0).takeIf { it != 0.0 }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap.mapType = GoogleMap.MAP_TYPE_NORMAL
        googleMap.uiSettings.isZoomControlsEnabled = true

        clusterManager = ClusterManager(this, googleMap)
        clusterManager.renderer = CustomMarkerRenderer(this, googleMap, clusterManager)

        googleMap.setOnCameraIdleListener(clusterManager)
        googleMap.setOnMarkerClickListener(clusterManager)

        addMarkersToMap()

        // 优先使用传入的用户位置，如果没有则主动获取当前位置
        if (userLat != null && userLng != null) {
            moveCameraToLocation(LatLng(userLat!!, userLng!!), 12f)
            addUserMarker(LatLng(userLat!!, userLng!!))
        } else {
            // 主动获取当前设备位置
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                    location?.let {
                        val myLocation = LatLng(it.latitude, it.longitude)
                        moveCameraToLocation(myLocation, 15f)
                        addUserMarker(myLocation)
                        Log.d("MapsActivity", "Camera moved to current location: ${it.latitude}, ${it.longitude}")
                    } ?: run {
                        // 没有位置信息时默认显示第一个物品
                        firstItemLocation()?.let { moveCameraToLocation(it, 10f) }
                    }
                }
            } else {
                firstItemLocation()?.let { moveCameraToLocation(it, 10f) }
            }
        }
    }

    private fun moveCameraToLocation(latLng: LatLng, zoom: Float) {
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoom))
    }

    private fun addUserMarker(latLng: LatLng) {
        googleMap.addMarker(
            MarkerOptions()
                .position(latLng)
                .title("My Location")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
        )
    }

    private fun firstItemLocation(): LatLng? {
        val firstItem = itemsList.firstOrNull { it.latitude != 0.0 && it.longitude != 0.0 }
        return firstItem?.let { LatLng(it.latitude, it.longitude) }
    }

    private fun addMarkersToMap() {
        for (item in itemsList) {
            if (item.latitude != 0.0 && item.longitude != 0.0) {
                clusterManager.addItem(MapItem(item.latitude, item.longitude, item.name, "${item.type}: ${item.description}", item))
            }
        }
        clusterManager.cluster()
    }

    data class MapItem(
        private val lat: Double,
        private val lng: Double,
        private val title: String,
        private val snippet: String,
        val todoItem: TodoItem
    ) : ClusterItem {
        override fun getPosition(): LatLng = LatLng(lat, lng)
        override fun getTitle(): String = title
        override fun getSnippet(): String = snippet
        override fun getZIndex(): Float? = null
    }

    inner class CustomMarkerRenderer(
        context: Context,
        map: GoogleMap,
        clusterManager: ClusterManager<MapItem>
    ) : DefaultClusterRenderer<MapItem>(context, map, clusterManager) {
        override fun onBeforeClusterItemRendered(item: MapItem, markerOptions: MarkerOptions) {
            markerOptions.title(item.title).snippet(item.snippet)
            markerOptions.icon(if (item.todoItem.type == "LOST") BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED) else BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
        }
    }
}