package com.example.lostfoundmap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lostfoundmap.adapters.ItemAdapter
import com.example.lostfoundmap.models.TodoItem
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ItemAdapter
    private lateinit var database: DatabaseReference
    private lateinit var radiusEditText: EditText
    private lateinit var searchWithinRadiusButton: Button
    private lateinit var createItemButton: Button
    private lateinit var showOnMapButton: Button
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var itemsList = mutableListOf<TodoItem>()
    private var allItems = mutableListOf<TodoItem>()
    private var currentUserLocation: Location? = null

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        radiusEditText = findViewById(R.id.radiusEditText)
        searchWithinRadiusButton = findViewById(R.id.searchWithinRadiusButton)
        createItemButton = findViewById(R.id.createItemButton)
        showOnMapButton = findViewById(R.id.showOnMapButton)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ItemAdapter(itemsList)
        recyclerView.adapter = adapter

        database = FirebaseDatabase.getInstance().reference.child("items")

        setupListeners()
        checkLocationPermissionAndGetLocation()
        loadItemsFromFirebase()
    }

    private fun setupListeners() {
        createItemButton.setOnClickListener {
            startActivity(Intent(this, CreateItemActivity::class.java))
        }

        showOnMapButton.setOnClickListener {
            val intent = Intent(this, MapsActivity::class.java)
            intent.putParcelableArrayListExtra("ITEMS_LIST", ArrayList(allItems))
            currentUserLocation?.let {
                intent.putExtra("USER_LAT", it.latitude)
                intent.putExtra("USER_LNG", it.longitude)
            }
            startActivity(intent)
        }

        searchWithinRadiusButton.setOnClickListener {
            performRadiusSearch()
        }
    }

    private fun checkLocationPermissionAndGetLocation() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                getCurrentLocation()
            }
            else -> {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
            }
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            currentUserLocation = location
        }
    }

    private fun loadItemsFromFirebase() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allItems.clear()
                for (itemSnapshot in snapshot.children) {
                    val item = itemSnapshot.getValue(TodoItem::class.java)
                    if (item != null) allItems.add(item)
                }
                itemsList.clear()
                itemsList.addAll(allItems)
                adapter.updateList(itemsList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Failed to load items: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun performRadiusSearch() {
        val radiusKm = radiusEditText.text.toString().toDoubleOrNull()
        if (radiusKm == null || radiusKm <= 0) {
            Toast.makeText(this, "Please enter a valid radius (e.g., 5)", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentUserLocation == null) {
            Toast.makeText(this, "Getting current location... Please try again", Toast.LENGTH_SHORT).show()
            getCurrentLocation()
            return
        }

        val userLat = currentUserLocation!!.latitude
        val userLng = currentUserLocation!!.longitude

        val filteredItems = allItems.filter { item ->
            if (item.latitude == 0.0 && item.longitude == 0.0) false
            else calculateDistance(userLat, userLng, item.latitude, item.longitude) <= radiusKm
        }

        itemsList.clear()
        itemsList.addAll(filteredItems)
        adapter.updateList(itemsList)

        Toast.makeText(this, "Found ${filteredItems.size} items within ${radiusKm}km", Toast.LENGTH_SHORT).show()
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) getCurrentLocation()
                else Toast.makeText(this, "Location permission required", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkLocationPermissionAndGetLocation()
    }
}