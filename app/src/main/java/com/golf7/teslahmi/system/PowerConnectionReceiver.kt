package com.golf7.teslahmi.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.golf7.teslahmi.MainActivity

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(launchIntent)
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                // 熄火断电钩子
            }
        }
    }
}
