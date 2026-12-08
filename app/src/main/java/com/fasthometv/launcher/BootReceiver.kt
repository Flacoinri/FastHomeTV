package com.fasthometv.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        val safeContext = if (action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            context.createDeviceProtectedStorageContext()
        } else {
            context
        }

        val userManager = safeContext.getSystemService(Context.USER_SERVICE) as? UserManager
        val isUnlocked = userManager?.isUserUnlocked ?: (action == Intent.ACTION_BOOT_COMPLETED)

        if (isUnlocked) {
            Thread {
                try {
                    SystemCommandRunner.enableAccessibilityAndDefaultHome(context)
                } catch (_: Exception) {
                }
            }.start()
        }

        val start = Intent(safeContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        try {
            safeContext.startActivity(start)
        } catch (_: Exception) {
        }
    }
}
