package com.taskmateaditya.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.taskmateaditya.R
import java.util.Locale

class Splash2Activity : AppCompatActivity() {

    private lateinit var flagText: TextView
    private lateinit var greetingText: TextView
    private lateinit var locationText: TextView

    private val requestPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                          (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
            if (granted) fetchLocation() else useLocaleFallback()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash2)

        flagText = findViewById(R.id.flagTopRight)
        greetingText = findViewById(R.id.greetingText)
        locationText = findViewById(R.id.locationText)

        useLocaleDefaults()
        checkOrRequestPermission()

        findViewById<Button>(R.id.btnGetStarted).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun checkOrRequestPermission() {
        val fineOk = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseOk = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineOk || coarseOk) fetchLocation()
        else requestPermission.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    private fun fetchLocation() {
        val client = LocationServices.getFusedLocationProviderClient(this)
        client.lastLocation
            .addOnSuccessListener { loc: Location? ->
                if (loc != null) {
                    updateUiWithLocation(loc)
                } else {
                    useLocaleFallback()
                }
            }
            .addOnFailureListener {
                useLocaleFallback()
            }
    }

    private fun updateUiWithLocation(loc: Location) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val results = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
            val addr = results?.firstOrNull()

            val city = addr?.locality ?: addr?.subAdminArea ?: ""
            val admin = addr?.adminArea ?: ""
            val countryCode = addr?.countryCode ?: Locale.getDefault().country

            val nameForHello = when {
                city.isNotBlank() -> city
                admin.isNotBlank() -> admin
                else -> addr?.countryName ?: "di sana"
            }

            greetingText.text = getString(R.string.hello_fmt, nameForHello)
            locationText.text = getString(R.string.loc_fmt,
                if (city.isNotBlank()) city else admin.ifBlank { addr?.countryName ?: "-" },
                addr?.countryName ?: "-")

            flagText.text = countryCodeToFlagEmoji(countryCode)
        } catch (e: Exception) {
            useLocaleFallback()
        }
    }

    private fun useLocaleFallback() {
        val locale = Locale.getDefault()
        val country = locale.displayCountry.ifBlank { "Bumi" }
        val region = locale.displayLanguage.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

        greetingText.text = getString(R.string.hello_fmt, country)
        locationText.text = getString(R.string.loc_fmt, region, country)
        flagText.text = countryCodeToFlagEmoji(locale.country)
    }

    private fun useLocaleDefaults() {
        val locale = Locale.getDefault()
        flagText.text = countryCodeToFlagEmoji(locale.country)
        greetingText.text = getString(R.string.detecting_location)
        locationText.text = ""
    }

    private fun countryCodeToFlagEmoji(countryCode: String?): String {
        if (countryCode.isNullOrBlank()) return "🏳️"
        val cc = countryCode.uppercase(Locale.US)
        if (cc.length != 2) return "🏳️"
        val base = 0x1F1E6
        val first = Character.toChars(base + (cc[0] - 'A'))
        val second = Character.toChars(base + (cc[1] - 'A'))
        return String(first) + String(second)
    }
}