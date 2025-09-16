// ✅ LocationStatusReceiver.kt
package com.example.emergencylocatorapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.TextView

class LocationStatusReceiver(private val statusView: TextView) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == "com.example.emergencylocatorapp.LOCATION_SENT") {
            statusView.text = "Status: Location sent!"
        }
    }

    companion object {
        fun intentFilter(): IntentFilter {
            return IntentFilter("com.example.emergencylocatorapp.LOCATION_SENT")
        }
    }
} 
