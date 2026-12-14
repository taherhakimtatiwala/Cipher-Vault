package com.example.disguise

import androidx.compose.ui.graphics.Color
import com.example.R

enum class DisguiseSkin(
    val id: String,
    val displayName: String,
    val appLabel: String,
    val aliasName: String,
    val triggerTitle: String,
    val triggerDescription: String,
    val iconResId: Int,
    val bgResId: Int,
    val mipmapResId: Int,
    val brandColor: Color
) {
    VAULT(
        id = "vault",
        displayName = "CipherVault (Default)",
        appLabel = "CipherVault",
        aliasName = "com.example.AliasVault",
        triggerTitle = "Standard Lock Screen",
        triggerDescription = "Standard vault lock screen with PIN, Password, or Pattern unlock.",
        iconResId = R.drawable.ic_launcher_foreground,
        bgResId = R.drawable.ic_launcher_background,
        mipmapResId = R.mipmap.ic_launcher,
        brandColor = Color(0xFF00E5FF)
    ),
    CALCULATOR(
        id = "calculator",
        displayName = "Calculator",
        appLabel = "Calculator",
        aliasName = "com.example.AliasCalculator",
        triggerTitle = "Hold 'tan' in Scientific Mode (3s)",
        triggerDescription = "Operates like a real calculator for all calculations. Switch to scientific mode and press & hold 'tan' for at least 3 seconds to reveal the vault.",
        iconResId = R.drawable.ic_fg_calculator,
        bgResId = R.drawable.ic_bg_calculator,
        mipmapResId = R.mipmap.ic_launcher_calculator,
        brandColor = Color(0xFFF97316)
    ),
    NOTES(
        id = "notes",
        displayName = "Simple Notes",
        appLabel = "Notes",
        aliasName = "com.example.AliasNotes",
        triggerTitle = "Hold Notes Icon (3s)",
        triggerDescription = "Write, organize, and manage real notes. Press and hold the Notes icon continuously for at least 3 seconds to open the vault login screen.",
        iconResId = R.drawable.ic_fg_notes,
        bgResId = R.drawable.ic_bg_notes,
        mipmapResId = R.mipmap.ic_launcher_notes,
        brandColor = Color(0xFFF59E0B)
    ),
    FLASHLIGHT(
        id = "flashlight",
        displayName = "Flashlight Torch",
        appLabel = "Flashlight",
        aliasName = "com.example.AliasFlashlight",
        triggerTitle = "Hold 'Flashlight' Text (3s)",
        triggerDescription = "Real flashlight with brightness, strobe, and screen light. Press and hold only the 'Flashlight' text beside the icon continuously for 3 seconds to open the vault login screen.",
        iconResId = R.drawable.ic_fg_flashlight,
        bgResId = R.drawable.ic_bg_flashlight,
        mipmapResId = R.mipmap.ic_launcher_flashlight,
        brandColor = Color(0xFFEAB308)
    );

    companion object {
        fun fromId(id: String): DisguiseSkin {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: VAULT
        }
    }
}
