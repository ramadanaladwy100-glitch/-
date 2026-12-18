package com.example.data.ramadan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** يستقبل تنبيه الإفطار/السحور، يظهر الإشعار، ويظبط اللي بعده. */
class RamadanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == RamadanReminders.ACTION_CANNON_IFTAR || action == RamadanReminders.ACTION_CANNON_FAJR) {
            val isIftar = action == RamadanReminders.ACTION_CANNON_IFTAR
            com.example.data.notifications.AlarmClock.markFired(context, RamadanReminders.cannonKey(isIftar))
            RamadanReminders.playCannon(context, isIftar)
            RamadanReminders.reschedule(context)
            return
        }
        val iftar = action != RamadanReminders.ACTION_SUHOOR
        com.example.data.notifications.AlarmClock.markFired(context, RamadanReminders.alarmKey(iftar))
        RamadanReminders.show(context, iftar)
        RamadanReminders.reschedule(context)
    }
}
