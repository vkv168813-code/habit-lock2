package com.vishwa.neverup

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class RingActivity : Activity(), LocationListener {

    private val sample = "Every morning is a new chance to stand up and begin again. " +
        "Small steps taken each day build a strong body and a strong mind. " +
        "Never ever give up on yourself because the work you do today shapes the person you will be tomorrow."

    private lateinit var info: TextView
    private lateinit var typeBox: EditText
    private var start: Location? = null
    private var lm: LocationManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.BLACK)
        root.setPadding(50, 100, 50, 50)

        val title = TextView(this)
        title.text = "Never Ever Give Up"
        title.textSize = 26f
        title.setTextColor(Color.WHITE)
        root.addView(title)

        info = TextView(this)
        info.textSize = 18f
        info.setTextColor(Color.parseColor("#E50914"))
        info.setPadding(0, 40, 0, 40)
        root.addView(info)

        val prefs = getSharedPreferences("alarm", Context.MODE_PRIVATE)
        val hasPlace = prefs.contains("place_lat")
        val km = prefs.getFloat("km", 1f)
        info.text = if (hasPlace) "Reach your saved place (within 20 m)"
        else "Walk or run $km km to stop the alarm"

        val tired = Button(this)
        tired.text = "Too tired? Type 50 words"
        tired.setOnClickListener {
            typeBox.visibility = android.view.View.VISIBLE
            sampleView.visibility = android.view.View.VISIBLE
        }
        root.addView(tired)

        sampleView = TextView(this)
        sampleView.text = sample
        sampleView.setTextColor(Color.WHITE)
        sampleView.visibility = android.view.View.GONE
        root.addView(sampleView)

        typeBox = EditText(this)
        typeBox.hint = "Type the text above here"
        typeBox.setTextColor(Color.WHITE)
        typeBox.setHintTextColor(Color.GRAY)
        typeBox.visibility = android.view.View.GONE
        typeBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val typed = s.toString().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                val target = sample.trim().split(Regex("\\s+")).take(50)
                if (typed.size >= 50 && typed.take(50) == target) stopAlarm()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        root.addView(typeBox)

        setContentView(root)

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 3f, this)
        } else {
            info.text = "Open the app once and allow Location, then try again"
        }
    }

    private lateinit var sampleView: TextView

    override fun onLocationChanged(loc: Location) {
        val prefs = getSharedPreferences("alarm", Context.MODE_PRIVATE)
        if (start == null) start = loc

        if (prefs.contains("place_lat")) {
            val place = Location("saved")
            place.latitude = prefs.getString("place_lat", "0")!!.toDouble()
            place.longitude = prefs.getString("place_lng", "0")!!.toDouble()
            val d = loc.distanceTo(place)
            info.text = "Distance to your place: ${d.toInt()} m"
            if (d <= 20f) stopAlarm()
        } else {
            val km = prefs.getFloat("km", 1f)
            val walked = start!!.distanceTo(loc)
            info.text = "Walked ${walked.toInt()} m of ${(km * 1000).toInt()} m"
            if (walked >= km * 1000f) stopAlarm()
        }
    }

    private fun stopAlarm() {
        lm?.removeUpdates(this)
        val s = Intent(this, RingService::class.java)
        s.action = "STOP"
        startService(s)
        finish()
    }

    override fun onBackPressed() {}

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}
}
