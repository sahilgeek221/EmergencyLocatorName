// ✅ SmsReceiver.kt
package com.example.emergencylocatorapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Telephony
import android.telephony.SmsMessage
import androidx.core.content.ContextCompat

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val bundle: Bundle? = intent.extras
            val pdus = bundle?.get("pdus") as? Array<*>
            val prefs = context?.getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
            val triggerCode = prefs?.getString("trigger_code", "SOS123") ?: "SOS123"

            pdus?.forEach {
                val format = bundle.getString("format")
                val sms = SmsMessage.createFromPdu(it as ByteArray, format)
                val msgBody = sms.messageBody
                if (msgBody.trim().equals(triggerCode, ignoreCase = true)) {
                    val serviceIntent = Intent(context, LocationService::class.java)
                    if (context != null) {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    }
                }
            }
        }
    }
} 