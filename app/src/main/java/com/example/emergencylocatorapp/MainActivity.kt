// ✅ MainActivity.kt (with broadcast receiver fix for Android 11+)
package com.example.emergencylocatorapp

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var triggerCodeInput: EditText
    private lateinit var saveButton: Button
    private lateinit var pickContactButton: Button
    private lateinit var listView: ListView
    private lateinit var triggerDisplay: TextView
    private lateinit var statusDisplay: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private var contactList = ArrayList<String>()

    private val CONTACT_PICK_REQUEST = 123

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        triggerCodeInput = findViewById(R.id.editTextTriggerCode)
        saveButton = findViewById(R.id.buttonSave)
        pickContactButton = findViewById(R.id.buttonPickContact)
        listView = findViewById(R.id.contactListView)
        triggerDisplay = findViewById(R.id.textTriggerCode)
        statusDisplay = findViewById(R.id.textStatus)

        loadContacts()

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, contactList)
        listView.adapter = adapter

        updateTriggerCodeDisplay()

        requestPermissions()

        saveButton.setOnClickListener {
            val triggerCode = triggerCodeInput.text.toString().trim()
            if (triggerCode.isNotEmpty()) {
                getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE).edit()
                    .putString("trigger_code", triggerCode)
                    .apply()
                updateTriggerCodeDisplay()
                Toast.makeText(this, "Trigger code saved", Toast.LENGTH_SHORT).show()
                triggerCodeInput.text.clear()
            } else {
                Toast.makeText(this, "Enter a trigger code", Toast.LENGTH_SHORT).show()
            }
        }

        pickContactButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            startActivityForResult(intent, CONTACT_PICK_REQUEST)
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val number = contactList[position]
            contactList.removeAt(position)
            saveContacts()
            adapter.notifyDataSetChanged()
            Toast.makeText(this, "Deleted: $number", Toast.LENGTH_SHORT).show()
        }

        // ✅ Register a broadcast listener for location sent event (fixed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                LocationStatusReceiver(statusDisplay),
                LocationStatusReceiver.intentFilter(),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            registerReceiver(
                LocationStatusReceiver(statusDisplay),
                LocationStatusReceiver.intentFilter()
            )
        }
    }

    private fun updateTriggerCodeDisplay() {
        val code = getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
            .getString("trigger_code", "Not set")
        triggerDisplay.text = "Trigger Code: $code"
    }

    private fun loadContacts() {
        val prefs = getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("contacts", emptySet()) ?: emptySet()
        contactList = ArrayList(saved)
    }

    private fun saveContacts() {
        val prefs = getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("contacts", contactList.toSet()).apply()
    }

    private fun requestPermissions() {
        val permissionsNeeded = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED)
            permissionsNeeded.add(Manifest.permission.RECEIVE_SMS)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED)
            permissionsNeeded.add(Manifest.permission.SEND_SMS)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            permissionsNeeded.add(Manifest.permission.READ_CONTACTS)

        if (permissionsNeeded.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsNeeded.toTypedArray(), 101)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == CONTACT_PICK_REQUEST && resultCode == Activity.RESULT_OK) {
            val uri: Uri? = data?.data
            val cursor = contentResolver.query(uri!!, null, null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val number = cursor.getString(numberIndex)
                cursor.close()

                if (PhoneNumberUtils.isGlobalPhoneNumber(number)) {
                    contactList.add(number)
                    saveContacts()
                    adapter.notifyDataSetChanged()
                }
            }
        }
    }
}
