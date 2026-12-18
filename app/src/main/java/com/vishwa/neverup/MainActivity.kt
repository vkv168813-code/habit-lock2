package com.vishwa.neverup

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    private val bg = Color.parseColor("#000000")
    private val red = Color.parseColor("#E50914")
    private val card = Color.parseColor("#14181D")
    private val line = Color.parseColor("#333A42")

    private lateinit var info: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(40, 90, 40, 60)
        scroll.addView(root)

        val title = TextView(this)
        title.text = "Never Ever Give Up Alarm"
        title.textSize = 26f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        root.addView(title)

        val sub = TextView(this)
        sub.text = "Walk 1 km to stop the alarm"
        sub.textSize = 15f
        sub.setTextColor(Color.parseColor("#B0B7BF"))
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, 10, 0, 40)
        root.addView(sub)

        info = TextView(this)
        info.textSize = 18f
        info.setTextColor(Color.WHITE)
        info.gravity = Gravity.CENTER
        info.setPadding(24, 40, 24, 40)
        info.background = rounded(card, red)
        root.addView(info)

        val set = Button(this)
        set.text = "Set alarm time"
        set.setTextColor(Color.WHITE)
        set.background = rounded(red, red)
        set.setOnClickListener { pickTime() }
        root.addView(set, params(40))

        val off = Button(this)
        off.text = "Cancel alarm"
        off.setTextColor(Color.WHITE)
        off.background = rounded(card, line)
        off.setOnClickListener { cancelAlarm() }
        root.addView(off, params(20))

        val perm = Button(this)
        perm.text = "Allow permissions"
        perm.setTextColor(Color.WHITE)
        perm.background = rounded(card, line)
        perm.setOnClickListener { askPermissions() }
        root.addView(perm, params(20))

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun params(top: Int): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        p.topMargin = top
        return p
    }

    private fun rounded(fill: Int, stroke: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.cornerRadius = 28f
        g.setStroke(3, stroke)
        return g
    }

    private fun prefs() = getSharedPreferences("alarm", Context.MODE_PRIVATE)

    private fun refresh() {
        val h = prefs().getInt("hour", -1)
        val m = prefs().getInt("minute", 0)
        info.text = if (h < 0) "No alarm set"
        else "Alarm at " + String.format("%02d:%02d", h, m)
    }

    private fun pickTime() {
        val now = Calendar.getInstance()
        TimePickerDialog(this, { _, h, m ->
            prefs().edit().putInt("hour", h).putInt("minute", m).apply()
            schedule(this, h, m)
            refresh()
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
    }

    private fun cancelAlarm() {
        prefs().edit().putInt("hour", -1).apply()
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(this))
        refresh()
    }

    private fun askPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 2)
            return
        }
        if (Build.VERSION.SDK_INT >= 31) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                return
            }
        }
        AlertDialog.Builder(this)
            .setMessage("All permissions are on")
            .setPositiveButton("OK", null)
            .show()
    }

    companion object {
        fun pending(c: Context): PendingIntent {
            val i = Intent(c, AlarmReceiver::class.java)
            return PendingIntent.getBroadcast(
                c, 100, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun schedule(c: Context, hour: Int, minute: Int) {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending(c))
        }
    }
}
