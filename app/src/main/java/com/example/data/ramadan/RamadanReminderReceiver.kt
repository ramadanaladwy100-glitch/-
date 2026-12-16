package com.example.data.ramadan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** يستقبل تنبيه الإفطار/السحور، يظهر الإشعار، ويظبط اللي بعده. */
class RamadanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val iftar = intent.action != RamadanReminders.ACTION_SUHOOR
        com.example.data.notifications.AlarmClock.markFired(context, RamadanReminders.alarmKey(iftar))
        RamadanReminders.show(context, iftar)
        RamadanReminders.reschedule(context)
    }
}
