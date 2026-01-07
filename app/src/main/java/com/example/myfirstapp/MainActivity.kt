package com.example.myfirstapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import kotlin.math.sqrt
import android.os.Handler
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority


class MainActivity : ComponentActivity(), SensorEventListener {


    // 🔴 CHANGE TO REAL EMERGENCY NUMBER
    private val emergencyNumber = "6291956818"

    // Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    // Sensors
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L

    // AI Gesture Trigger
    private lateinit var gestureDetector: GestureDetector
    private var sosTriggered = false   // spam protection

    // ================= PERMISSIONS =================

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result.values.all { it }) {
                triggerSOS()
            } else {
                Toast.makeText(this, "Permissions required", Toast.LENGTH_LONG).show()
            }
        }

    // ================= ON CREATE =================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // ✅ FIXED: GestureDetector now matches its definition
        gestureDetector = GestureDetector {
            triggerSOS()
        }

        setContent {
            MainScreen(
                onManualSOS = { triggerSOS() },
                onFakeCall = { startFakeCall() }
            )
        }
    }

    // ================= SHAKE DETECTION =================

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val acceleration = sqrt((x * x + y * y + z * z).toDouble())
        val now = System.currentTimeMillis()

        if (acceleration > 15 && now - lastShakeTime > 3000 && !sosTriggered) {
            lastShakeTime = now
            triggerSOS()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    // ================= SOS CORE =================

    private fun triggerSOS() {
        if (sosTriggered) return
        sosTriggered = true

        if (!hasAllPermissions()) {
            requestPermissions()
            sosTriggered = false
            return
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2000
        ).build()

        // ✅ FIX: Store callback in a variable
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return

                val message =
                    "🚨 SOS ALERT 🚨\nI need help!\n\n📍 Location:\n" +
                            "https://maps.google.com/?q=${location.latitude},${location.longitude}"

                sendSMS(message)
                makeEmergencyCall()

                Toast.makeText(
                    this@MainActivity,
                    "SOS Activated!",
                    Toast.LENGTH_LONG
                ).show()

                // ✅ FIX: remove updates using SAME callback
                fusedLocationClient.removeLocationUpdates(this)

                // Reset after 1 minute
                Handler(Looper.getMainLooper()).postDelayed({
                    sosTriggered = false
                }, 60_000)
            }
        }

        // ✅ Correct usage

    }




    // ================= ACTIONS =================

    private fun sendSMS(message: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$emergencyNumber")
            putExtra("sms_body", message)
        }
        startActivity(intent)
    }

    private fun makeEmergencyCall() {
        startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$emergencyNumber"))
        )
    }

    private fun startFakeCall() {
        startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:1234567890"))
        )
    }

    // ================= PERMISSIONS HELPERS =================

    private fun hasAllPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.SEND_SMS
            )
        )
    }
}

// ================= UI =================

@Composable
fun MainScreen(
    onManualSOS: () -> Unit,
    onFakeCall: () -> Unit
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }
    var useFrontCamera by remember { mutableStateOf(true) }

    LaunchedEffect(useFrontCamera) {
        CameraPreview(
            context = context,
            previewView = previewView,
            useFrontCamera = useFrontCamera
        ).startCamera(context as ComponentActivity)
    }

    Surface(color = Color.Black) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "Women Safety App",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )

            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            Button(
                onClick = onManualSOS,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(55.dp)
            ) {
                Text("SOS", color = Color.White)
            }

            Button(
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    if (useFrontCamera) "Switch to Back Camera"
                    else "Switch to Front Camera"
                )
            }

            Button(
                onClick = onFakeCall,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .fillMaxWidth()
            ) {
                Text("Fake Call")
            }
        }
    }
}
