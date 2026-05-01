package com.example.attendancetracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.LocationServices
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var locationText: TextView
    private var latestLocation: Location? = null
    private var currentPhotoUri: Uri? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (cameraGranted && locationGranted) {
            getLastKnownLocation()
            capturePhoto()
        } else {
            statusText.text = "Permissions denied. Camera and location are required."
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && currentPhotoUri != null) {
            val location = latestLocation
            statusText.text = if (location != null) {
                "Attendance saved with photo and location."
            } else {
                "Photo saved, but location unavailable."
            }
            locationText.text = location?.let {
                "Lat: ${it.latitude}, Lng: ${it.longitude}\nPhoto: $currentPhotoUri"
            } ?: "Location unavailable\nPhoto: $currentPhotoUri"
        } else {
            statusText.text = "Photo capture canceled."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        locationText = findViewById(R.id.locationText)
        val captureButton: Button = findViewById(R.id.captureButton)

        captureButton.setOnClickListener {
            requestNeededPermissionsAndCapture()
        }
    }

    private fun requestNeededPermissionsAndCapture() {
        val needsCamera = ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
        val needsLocation = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED

        if (needsCamera || needsLocation) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION)
            )
        } else {
            getLastKnownLocation()
            capturePhoto()
        }
    }

    private fun getLastKnownLocation() {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                latestLocation = location
            }
        }
    }

    private fun capturePhoto() {
        val photoFile = createImageFile()
        currentPhotoUri = FileProvider.getUriForFile(
            this,
            "${BuildConfig.APPLICATION_ID}.provider",
            photoFile
        )

        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri)
        }
        cameraLauncher.launch(intent)
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val storageDir = getExternalFilesDir("Pictures")!!
        return File.createTempFile("ATTENDANCE_${timeStamp}_", ".jpg", storageDir)
    }
}
