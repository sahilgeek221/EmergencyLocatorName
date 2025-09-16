// ✅ LocationService.kt
package com.example.emergencylocatorapp

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

class LocationService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        getLocationAndSendSms()
    }

    private fun startForegroundNotification() {
        val channelId = "location_channel"
        val channelName = "Location Service Channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Sending Location")
            .setContentText("Getting your location and sending SMS...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build()

        startForeground(1, notification)
    }

    private fun getLocationAndSendSms() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }

        fusedClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val url = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
                val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
                val contacts = prefs.getStringSet("contacts", emptySet())

                for (number in contacts.orEmpty()) {
                    try {
                        SmsManager.getDefault().sendTextMessage(number, null, "Emergency Location: $url", null, null)
                    } catch (e: Exception) {
                        Log.e("LocationService", "Failed to send SMS: $e")
                    }
                }

                // Notify UI that location was sent
                val statusIntent = Intent("com.example.emergencylocatorapp.LOCATION_SENT")
                sendBroadcast(statusIntent)
            }
            stopSelf()
        }.addOnFailureListener {
            Log.e("LocationService", "Location failed: ${it.message}")
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
