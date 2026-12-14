package com.example.security

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.WindowManager

/**
 * Manages Window-level Screen Protection (FLAG_SECURE):
 * - Blocks system screenshots
 * - Blocks screen recordings (system & MediaProjection)
 * - Blanks non-secure virtual displays and screen streaming/casting
 * - Hides app content in the Recents switcher
 */
object ScreenProtectionManager {
    private const val PREFS_NAME = "cipher_vault_prefs"
    private const val KEY_SCREEN_PROTECTION = "screen_protection_enabled"

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SCREEN_PROTECTION, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SCREEN_PROTECTION, enabled)
            .apply()
    }

    fun applyToActivity(activity: Activity, enabled: Boolean) {
        if (enabled) {
            activity.window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.setRecentsScreenshotEnabled(false)
            }
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.setRecentsScreenshotEnabled(true)
            }
        }
    }
}
