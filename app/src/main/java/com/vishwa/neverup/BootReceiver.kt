
package com.vishwa.neverup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent?
    ) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {

            val prefs = context.getSharedPreferences(
                "alarm",
                Context.MODE_PRIVATE
            )

            val hour = prefs.getInt("hour", -1)
            val minute = prefs.getInt("minute", 0)

            if (hour >= 0) {
                MainActivity.schedule(
                    context,
                    hour,
                    minute
                )
            }
        }
    }
}
