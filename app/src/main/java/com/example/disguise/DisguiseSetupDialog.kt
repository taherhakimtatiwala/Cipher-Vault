package com.example.disguise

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
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
fun DisguiseSetupDialog(
    onDismiss: () -> Unit,
    onSkinSelected: (DisguiseSkin) -> Unit
) {
    val context = LocalContext.current
    val colors = VaultTheme.colors
    var selectedSkin by remember { mutableStateOf(DisguiseSkin.CALCULATOR) }
    var previewSkin by remember { mutableStateOf<DisguiseSkin?>(null) }

    // Interactive Preview
    previewSkin?.let { skin ->
        Dialog(
            onDismissRequest = { previewSkin = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (skin) {
                    DisguiseSkin.CALCULATOR -> CalculatorSkinScreen(
                        onSecretUnlockTriggered = { previewSkin = null },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.NOTES -> NotesSkinScreen(
                        onSecretUnlockTriggered = { previewSkin = null },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.FLASHLIGHT -> FlashlightSkinScreen(
                        onSecretUnlockTriggered = { previewSkin = null },
                        previewMode = true,
                        onExitPreview = { previewSkin = null }
                    )
                    DisguiseSkin.VAULT -> {}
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryAccent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Masks, contentDescription = null, tint = colors.primaryAccent)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Choose App Disguise",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Select which decoy app CipherVault mimics",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Pick from a preset list of decoy applications. The launcher icon, label, and UI will match the chosen skin with 100% functional parity.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Skins List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(DisguiseSkin.entries.filter { it != DisguiseSkin.VAULT }) { skin ->
                        val isSelected = selectedSkin == skin
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) skin.brandColor else colors.outline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedSkin = skin },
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
                                            .size(44.dp)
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
                                        Text(
                                            text = skin.displayName,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "App Label: \"${skin.appLabel}\"",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { previewSkin = skin },
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f)),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Visibility, contentDescription = "Preview", tint = colors.primaryAccent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Preview", fontSize = 11.sp, color = colors.primaryAccent)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(imageVector = Icons.Default.VpnKey, contentDescription = null, tint = skin.brandColor, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Unlock: ${skin.triggerTitle}",
                                            color = colors.textMuted,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Keep Default", color = colors.textSecondary)
                    }
                    Button(
                        onClick = {
                            onSkinSelected(selectedSkin)
                        },
                        modifier = Modifier.weight(2f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = colors.onPrimaryAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply ${selectedSkin.appLabel}", color = colors.onPrimaryAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
