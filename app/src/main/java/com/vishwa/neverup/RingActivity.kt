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
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class RingActivity : Activity(), LocationListener {

    // Exactly 50 words.
    private val sample =
        "Every morning is a new chance to stand up and begin again. " +
        "Small steps taken each day build a strong body and a strong mind. " +
        "Never ever give up on yourself, because the work you do today " +
        "shapes the person you will be tomorrow. Get up now and keep going."

    private lateinit var info: TextView
    private lateinit var placesInfo: TextView
    private lateinit var tiredButton: Button
    private lateinit var sampleView: TextView
    private lateinit var typeBox: EditText
    private lateinit var wordCount: TextView

    private var start: Location? = null
    private var lm: LocationManager? = null
    private var stopped = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.BLACK)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(50, 100, 50, 50)
        scroll.addView(root)

        val title = TextView(this)
        title.text = "Never Ever Give Up"
        title.textSize = 26f
        title.setTextColor(Color.WHITE)
        root.addView(title)

        info = TextView(this)
        info.textSize = 18f
        info.setTextColor(Color.parseColor("#E50914"))
        info.setPadding(0, 40, 0, 20)
        root.addView(info)

        placesInfo = TextView(this)
        placesInfo.textSize = 15f
        placesInfo.setTextColor(Color.parseColor("#B0B7BF"))
        placesInfo.setPadding(0, 0, 0, 40)
        root.addView(placesInfo)

        val prefs = getSharedPreferences("alarm", Context.MODE_PRIVATE)
        val km = prefs.getFloat("km", 1f)
        info.text = "Walk $km km to stop the alarm"
        val places = loadPlaces(prefs.getString("places", "") ?: "")
        placesInfo.text = if (places.isEmpty()) "No saved places yet"
        else "Or reach one of your ${places.size} saved places"

        tiredButton = Button(this)
        tiredButton.text = "Emergency: I cannot get up"
        tiredButton.setOnClickListener {
            sampleView.visibility = View.VISIBLE
            typeBox.visibility = View.VISIBLE
            wordCount.visibility = View.VISIBLE
            tiredButton.visibility = View.GONE
        }
        root.addView(tiredButton)

        sampleView = TextView(this)
        sampleView.text = sample
        sampleView.textSize = 17f
        sampleView.setTextColor(Color.WHITE)
        sampleView.setPadding(0, 30, 0, 30)
        sampleView.visibility = View.GONE
        root.addView(sampleView)

        typeBox = EditText(this)
        typeBox.hint = "Type the text above here"
        typeBox.setTextColor(Color.WHITE)
        typeBox.setHintTextColor(Color.GRAY)
        typeBox.visibility = View.GONE
        typeBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                checkTyping(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        root.addView(typeBox)

        wordCount = TextView(this)
        wordCount.setTextColor(Color.GRAY)
        wordCount.visibility = View.GONE
        root.addView(wordCount)

        setContentView(scroll)

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 3f, this)
        } else {
            info.text = "Allow Location in the app, or use the emergency button"
        }
    }

    private fun words(text: String): List<String> =
        text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun checkTyping(typedText: String) {
        val target = words(sample)
        val typed = words(typedText)
        wordCount.text = "${minOf(typed.size, target.size)} of ${target.size} words"
        if (typed.size >= target.size && typed.take(target.size) == target) {
            stopAlarm()
        }
    }

    private fun loadPlaces(raw: String): List<Location> {
        val out = mutableListOf<Location>()
        for (line in raw.split("\n")) {
            val p = line.split("|")
            if (p.size >= 3) {
                val lat = p[1].toDoubleOrNull()
                val lng = p[2].toDoubleOrNull()
                if (lat != null && lng != null) {
                    val l = Location(p[0])
                    l.latitude = lat
                    l.longitude = lng
                    out.add(l)
                }
            }
        }
        return out
    }

    override fun onLocationChanged(loc: Location) {
        if (stopped) return
        val prefs = getSharedPreferences("alarm", Context.MODE_PRIVATE)
        if (start == null) start = loc

        // Way 1: walked far enough.
        val km = prefs.getFloat("km", 1f)
        val walked = start!!.distanceTo(loc)
        info.text = "Walked ${walked.toInt()} m of ${(km * 1000).toInt()} m"
        if (walked >= km * 1000f) {
            stopAlarm()
            return
        }

        // Way 2: reached any saved place.
        val places = loadPlaces(prefs.getString("places", "") ?: "")
        var nearest = Float.MAX_VALUE
        for (p in places) {
            val d = loc.distanceTo(p)
            if (d < nearest) nearest = d
            if (d <= 20f) {
                stopAlarm()
                return
            }
        }
        if (places.isNotEmpty()) {
            placesInfo.text = "Nearest saved place: ${nearest.toInt()} m away"
        }
    }

    private fun stopAlarm() {
        if (stopped) return
        stopped = true
        lm?.removeUpdates(this)
        val s = Intent(this, RingService::class.java)
        s.action = RingService.ACTION_STOP
        startService(s)
        finish()
    }

    override fun onDestroy() {
        lm?.removeUpdates(this)
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back is blocked while the alarm rings.
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}
}
