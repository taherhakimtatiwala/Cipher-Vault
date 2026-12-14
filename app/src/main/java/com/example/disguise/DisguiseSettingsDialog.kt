package com.example.disguise

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.VaultTheme

@Composable
fun DisguiseSettingsDialog(
    onDismiss: () -> Unit,
    onSkinApplied: (DisguiseSkin, Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = VaultTheme.colors
    var isDisguiseActive by remember { mutableStateOf(DisguiseManager.isDisguiseEnabled(context)) }
    var selectedSkin by remember { mutableStateOf(DisguiseManager.getActiveSkin(context)) }
    var previewSkin by remember { mutableStateOf<DisguiseSkin?>(null) }

    // If an interactive preview is requested, render the skin in full screen preview mode
    previewSkin?.let { skin ->
        Dialog(
            onDismissRequest = { previewSkin = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (skin) {
                    DisguiseSkin.CALCULATOR -> CalculatorSkinScreen(
                        onSecretUnlockTriggered = {
                            Toast.makeText(context, "Secret Trigger Verified!", Toast.LENGTH_SHORT).show()
                            previewSkin = null
                        },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.NOTES -> NotesSkinScreen(
                        onSecretUnlockTriggered = {
                            Toast.makeText(context, "Secret Trigger Verified!", Toast.LENGTH_SHORT).show()
                            previewSkin = null
                        },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.FLASHLIGHT -> FlashlightSkinScreen(
                        onSecretUnlockTriggered = {
                            Toast.makeText(context, "Secret Trigger Verified!", Toast.LENGTH_SHORT).show()
                            previewSkin = null
                        },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.VAULT -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(colors.background),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Standard CipherVault has no disguise.", color = colors.textPrimary)
                        }
                    }
                }
            }
        }
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(20.dp)),
            color = colors.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Disguise Mode",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Camouflage launcher identity & decoy UI",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = colors.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Master Disguise Switch
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Disguise Camouflage",
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (isDisguiseActive) "App mimics ${selectedSkin.displayName}" else "Standard Vault icon & direct lock screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Switch(
                            checked = isDisguiseActive,
                            onCheckedChange = { enabled ->
                                isDisguiseActive = enabled
                                if (enabled && selectedSkin == DisguiseSkin.VAULT) {
                                    selectedSkin = DisguiseSkin.CALCULATOR
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.primaryAccent,
                                checkedTrackColor = colors.primaryAccent.copy(alpha = 0.4f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "SELECT DECOY APPLICATION SKIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primaryAccent,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Skins List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(DisguiseSkin.entries.filter { it != DisguiseSkin.VAULT }) { skin ->
                        val isSelected = selectedSkin == skin
                        val isCurrentSaved = DisguiseManager.getActiveSkin(context) == skin && DisguiseManager.isDisguiseEnabled(context)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) skin.brandColor else colors.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedSkin = skin
                                    isDisguiseActive = true
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) skin.brandColor.copy(alpha = 0.10f) else colors.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = skin.bgResId),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Image(
                                            painter = painterResource(id = skin.iconResId),
                                            contentDescription = skin.displayName,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = skin.displayName,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary,
                                                fontSize = 16.sp
                                            )
                                            if (isCurrentSaved) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(skin.brandColor.copy(alpha = 0.2f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        color = skin.brandColor,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Launcher Label: \"${skin.appLabel}\"",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { previewSkin = skin },
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f)),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Visibility, contentDescription = "Preview", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Preview", fontSize = 12.sp, color = colors.primaryAccent)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.VpnKey,
                                            contentDescription = null,
                                            tint = skin.brandColor,
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Secret Trigger: ${skin.triggerTitle}",
                                                color = skin.brandColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = skin.triggerDescription,
                                                color = colors.textMuted,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Disguise Mode switches your Home Screen icon, App Drawer name, and Recent Apps preview & header. Note: Android OS locks the system Settings > App info screen to the installed APK manifest name.",
                        color = colors.textMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val targetSkin = if (isDisguiseActive) selectedSkin else DisguiseSkin.VAULT
                        onSkinApplied(targetSkin, isDisguiseActive)
                        Toast.makeText(
                            context,
                            if (isDisguiseActive) "Disguise set to ${targetSkin.appLabel}!" else "Disguise Mode disabled.",
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = colors.onPrimaryAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDisguiseActive) "APPLY ${selectedSkin.appLabel.uppercase()} DISGUISE" else "RESTORE STANDARD VAULT IDENTITY",
                        color = colors.onPrimaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
