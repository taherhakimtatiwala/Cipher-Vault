package com.example.ui.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ActiveVaultSession
import com.example.ui.theme.VaultTheme

@Composable
fun VaultSettingsDialog(
    session: ActiveVaultSession,
    onDismiss: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onCreateNewVault: (isDuress: Boolean) -> Unit,
    onOpenDisguiseSettings: () -> Unit = {},
    onSwitchVaultClick: () -> Unit = {},
    onDeleteVault: () -> Unit,
    onLockVault: () -> Unit
) {
    val colors = VaultTheme.colors
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Color(session.colorCode),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "VAULT CONFIGURATION",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }

                // Active Vault Type Card
                if (session.isDuressDecoy) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = colors.rose.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "DECOY / DURESS VAULT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.rose
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Vault '${session.name}' is designed for forced duress situations. It displays innocuous decoy data.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                lineHeight = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Biometric Binding Setting (Primary / Default Vault Only - Prohibited on Decoy/Hidden Vaults)
                if (session.isDefaultVault && !session.isDuressDecoy) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = colors.emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Biometric Direct Link",
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            Switch(
                                checked = session.isBiometricAllowed,
                                onCheckedChange = { onToggleBiometric(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.emerald,
                                    checkedTrackColor = colors.emerald.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Decoy Vault Button
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCreateNewVault(true)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.6f))
                ) {
                    Icon(imageVector = Icons.Default.Masks, contentDescription = null, tint = colors.rose)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Decoy / Duress Vault", color = colors.rose, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Add Hidden Vault Button
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCreateNewVault(false)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = colors.primaryAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Another Hidden Vault", color = colors.primaryAccent, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Disguise Mode & Decoy Skins
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenDisguiseSettings()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.amber.copy(alpha = 0.5f))
                ) {
                    Icon(imageVector = Icons.Default.Masks, contentDescription = null, tint = colors.amber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Disguise Mode & Decoy Skins", color = colors.amber, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Lock Vault
                Button(
                    onClick = {
                        onDismiss()
                        onLockVault()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock & Zeroize Key Memory")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Delete Vault Button
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = colors.rose,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Destroy This Vault & Shred All Items",
                        color = colors.rose,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = "Destroy Vault '${session.name}'?",
                    fontWeight = FontWeight.Bold,
                    color = colors.rose
                )
            },
            text = {
                Text(
                    text = "All encrypted files in this vault will be shredded and the vault key destroyed forever. This action cannot be reversed.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDeleteVault()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.rose,
                        contentColor = Color.White
                    )
                ) {
                    Text("Confirm Destruction")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.textPrimary)
                }
            },
            containerColor = colors.surface
        )
    }
}
