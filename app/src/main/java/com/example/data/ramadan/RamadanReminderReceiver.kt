package com.example.data.ramadan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** يستقبل تنبيه الإفطار/السحور، يظهر الإشعار، ويظبط اللي بعده. */
class RamadanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val iftar = intent.action != RamadanReminders.ACTION_SUHOOR
        RamadanReminders.show(context, iftar)
        RamadanReminders.reschedule(context)
    }
}
