package com.example.disguise

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.util.Log

object DisguiseManager {
    private const val PREFS_NAME = "disguise_settings"
    private const val KEY_DISGUISE_ENABLED = "key_disguise_enabled"
    private const val KEY_ACTIVE_SKIN = "key_active_skin"
    private const val KEY_SETUP_PROMPTED = "key_setup_prompted"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isDisguiseEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_DISGUISE_ENABLED, false) && getActiveSkin(context) != DisguiseSkin.VAULT
    }

    fun setDisguiseEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_DISGUISE_ENABLED, enabled).apply()
        val currentSkin = getActiveSkin(context)
        applyLauncherAlias(context, currentSkin, enabled)
    }

    fun getActiveSkin(context: Context): DisguiseSkin {
        val skinId = getPrefs(context).getString(KEY_ACTIVE_SKIN, DisguiseSkin.VAULT.id) ?: DisguiseSkin.VAULT.id
        return DisguiseSkin.fromId(skinId)
    }

    fun setActiveSkin(context: Context, skin: DisguiseSkin, enabled: Boolean = true) {
        if (enabled && skin == DisguiseSkin.NOTES) {
            DecoyNotesStorage.purgeLegacySeedData(context)
        }
        getPrefs(context).edit()
            .putString(KEY_ACTIVE_SKIN, skin.id)
            .putBoolean(KEY_DISGUISE_ENABLED, enabled && skin != DisguiseSkin.VAULT)
            .apply()
        applyLauncherAlias(context, skin, enabled && skin != DisguiseSkin.VAULT)
    }

    /**
     * Immediately persists the in-app disguise interface without toggling launcher aliases mid-panic,
     * preventing Android OEM launchers from killing/restarting the foreground activity.
     */
    fun enableInstantDisguiseUi(context: Context, skin: DisguiseSkin) {
        val safeSkin = if (skin == DisguiseSkin.VAULT) DisguiseSkin.CALCULATOR else skin
        if (safeSkin == DisguiseSkin.NOTES) {
            DecoyNotesStorage.purgeLegacySeedData(context)
        }
        getPrefs(context).edit()
            .putString(KEY_ACTIVE_SKIN, safeSkin.id)
            .putBoolean(KEY_DISGUISE_ENABLED, true)
            .apply()
    }

    fun isSetupPrompted(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SETUP_PROMPTED, false)
    }

    fun markSetupPrompted(context: Context) {
        getPrefs(context).edit().putBoolean(KEY_SETUP_PROMPTED, true).apply()
    }

    private fun resolveDeclaredComponent(context: Context, shortName: String): ComponentName? {
        val pm = context.packageManager
        val packageName = context.packageName
        val candidates = listOf(
            ComponentName(packageName, "com.example.$shortName"),
            ComponentName(packageName, "$packageName.$shortName")
        ).distinct()

        for (comp in candidates) {
            try {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(comp, PackageManager.MATCH_DISABLED_COMPONENTS)
                return comp
            } catch (_: Throwable) {
                // Try next candidate
            }
        }
        return null
    }

    /**
     * Ensures the enabled launcher activity-alias matches the persisted disguise configuration
     * without issuing redundant PackageManager toggles.
     */
    fun syncLauncherAliasIfNeeded(context: Context) {
        val enabled = isDisguiseEnabled(context)
        val skin = getActiveSkin(context)
        applyLauncherAlias(context, skin, enabled)
    }

    /**
     * Toggles activity-alias components in AndroidManifest via PackageManager.setComponentEnabledSetting()
     * so that launcher icon and app title dynamically change without reinstalling.
     * Note: Android OS locks System Settings -> App Info to the static <application> manifest label/icon.
     */
    fun applyLauncherAlias(context: Context, skin: DisguiseSkin, isDisguiseActive: Boolean) {
        val pm = context.packageManager
        val packageName = context.packageName
        val shortNames = listOf(
            "AliasVault",
            "AliasCalculator",
            "AliasNotes",
            "AliasFlashlight"
        )

        val targetShortName = if (!isDisguiseActive || skin == DisguiseSkin.VAULT) {
            "AliasVault"
        } else {
            skin.aliasName.substringAfterLast('.')
        }

        fun setStateIfNeeded(comp: ComponentName, desiredState: Int) {
            try {
                val current = pm.getComponentEnabledSetting(comp)
                if (current != desiredState) {
                    pm.setComponentEnabledSetting(comp, desiredState, PackageManager.DONT_KILL_APP)
                }
            } catch (_: Throwable) {
                // Gracefully ignore alternative manifest prefix if not matched
            }
        }

        // 1. First enable target alias to avoid transient 0-alias state in system launcher
        val resolvedTarget = resolveDeclaredComponent(context, targetShortName)
        if (resolvedTarget != null) {
            setStateIfNeeded(resolvedTarget, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        } else {
            listOf(
                ComponentName(packageName, "com.example.$targetShortName"),
                ComponentName(packageName, "$packageName.$targetShortName")
            ).distinct().forEach { comp ->
                setStateIfNeeded(comp, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            }
        }

        // 2. Disable all other aliases
        for (shortName in shortNames) {
            if (shortName == targetShortName) continue
            val resolvedOther = resolveDeclaredComponent(context, shortName)
            if (resolvedOther != null) {
                setStateIfNeeded(resolvedOther, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            } else {
                listOf(
                    ComponentName(packageName, "com.example.$shortName"),
                    ComponentName(packageName, "$packageName.$shortName")
                ).distinct().forEach { comp ->
                    setStateIfNeeded(comp, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
                }
            }
        }

        // 3. Ensure MainActivity itself always remains enabled so the OS task is never killed
        val resolvedMain = resolveDeclaredComponent(context, "MainActivity")
        if (resolvedMain != null) {
            setStateIfNeeded(resolvedMain, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        } else {
            listOf(
                ComponentName(packageName, "com.example.MainActivity"),
                ComponentName(packageName, "$packageName.MainActivity")
            ).distinct().forEach { mainComp ->
                setStateIfNeeded(mainComp, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            }
        }
    }
}
