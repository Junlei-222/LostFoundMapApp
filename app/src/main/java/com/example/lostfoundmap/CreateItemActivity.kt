package com.example.lostfoundmap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.lostfoundmap.models.TodoItem
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.widget.Autocomplete
import com.google.android.libraries.places.widget.AutocompleteActivity
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class CreateItemActivity : AppCompatActivity() {

    private lateinit var itemNameEditText: EditText
    private lateinit var descriptionEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var locationTextEdit: TextView
    private lateinit var radioLost: RadioButton
    private lateinit var radioFound: RadioButton
    private lateinit var btnCurrentLocation: Button
    private lateinit var btnSubmit: Button

    private lateinit var database: DatabaseReference
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var selectedLatitude = 0.0
    private var selectedLongitude = 0.0
    private var selectedLocationName = ""

    companion object {
        private const val AUTOCOMPLETE_REQUEST_CODE = 1001
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_item)

        itemNameEditText = findViewById(R.id.itemNameEditText)
        descriptionEditText = findViewById(R.id.descriptionEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        locationTextEdit = findViewById(R.id.locationTextEdit)
        radioLost = findViewById(R.id.radioLost)
        radioFound = findViewById(R.id.radioFound)
        btnCurrentLocation = findViewById(R.id.btnCurrentLocation)
        btnSubmit = findViewById(R.id.btnSubmit)

        database = FirebaseDatabase.getInstance().reference.child("items")
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setupListeners()
    }

    private fun setupListeners() {
        locationTextEdit.setOnClickListener { showPlaceAutocomplete() }
        btnCurrentLocation.setOnClickListener { checkLocationPermissionAndGetCurrentLocation() }
        btnSubmit.setOnClickListener { saveItemToDatabase() }
    }

    private fun showPlaceAutocomplete() {
        val fields = listOf(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG, Place.Field.ADDRESS)
        val intent = Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields).build(this)
        startActivityForResult(intent, AUTOCOMPLETE_REQUEST_CODE)
    }

    private fun checkLocationPermissionAndGetCurrentLocation() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> getCurrentLocation()
            else -> ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let {
                selectedLatitude = it.latitude
                selectedLongitude = it.longitude
                selectedLocationName = "Current Location: ${it.latitude}, ${it.longitude}"
                locationTextEdit.text = selectedLocationName
                Toast.makeText(this, "Location obtained: ${it.latitude}, ${it.longitude}", Toast.LENGTH_LONG).show()
            } ?: Toast.makeText(this, "Unable to get current location", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AUTOCOMPLETE_REQUEST_CODE) {
            when (resultCode) {
                RESULT_OK -> {
                    data?.let {
                        val place = Autocomplete.getPlaceFromIntent(it)
                        place.latLng?.let { latLng ->
                            selectedLatitude = latLng.latitude
                            selectedLongitude = latLng.longitude
                            selectedLocationName = place.address ?: place.name ?: ""
                            locationTextEdit.text = selectedLocationName
                        }
                    }
                }
                AutocompleteActivity.RESULT_ERROR -> {
                    data?.let {
                        val status = Autocomplete.getStatusFromIntent(it)
                        Toast.makeText(this, "Error: ${status.statusMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) getCurrentLocation()
                else Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveItemToDatabase() {
        Log.d("CREATE_ITEM", "saveItemToDatabase called")

        val name = itemNameEditText.text.toString().trim()
        val description = descriptionEditText.text.toString().trim()
        val type = if (radioLost.isChecked) "LOST" else "FOUND"
        val phone = phoneEditText.text.toString().trim()
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        // 验证必填字段
        if (name.isEmpty() || description.isEmpty() || phone.isEmpty() || selectedLocationName.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields and select a location", Toast.LENGTH_SHORT).show()
            Log.e("CREATE_ITEM", "Missing fields: name=$name, desc=$description, phone=$phone, location=$selectedLocationName")
            return
        }

        val itemId = database.push().key ?: ""
        val newItem = TodoItem(
            id = itemId, name = name, description = description, type = type,
            phone = phone, date = date, location = selectedLocationName,
            latitude = selectedLatitude, longitude = selectedLongitude, imageUri = ""
        )

        // 保存到 Firebase
        database.child(itemId).setValue(newItem)
            .addOnSuccessListener {
                Toast.makeText(this, "Item saved successfully", Toast.LENGTH_SHORT).show()
                Log.d("CREATE_ITEM", "Save success, finishing activity")
                finish() // 关闭当前页面，返回主界面
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("CREATE_ITEM", "Save failed", e)
            }
    }
}