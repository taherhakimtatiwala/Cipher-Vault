package com.example.ui.info

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.VaultTheme

@Composable
fun SecurityWhitepaperDialog(
    onDismiss: () -> Unit
) {
    val colors = VaultTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EnhancedEncryption,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SECURITY SPECIFICATION",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Zero-Knowledge Plausible Deniability",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryGlow
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 1: Unified PIN Routing & Zero-Index Architecture
                SpecSection(
                    icon = Icons.Default.Route,
                    title = "1. PIN-Based Routing & Plausible Deniability",
                    badgeColor = colors.primaryAccent
                ) {
                    Text(
                        text = "The application maintains NO plaintext directory or index of vaults. When a PIN is typed:\n" +
                                "• The system runs PBKDF2-HMAC-SHA256 (100,000 iterations) with a 256-bit salt.\n" +
                                "• It tests the derived key against each vault's canary verifier block using AES-256-GCM authenticated decryption.\n" +
                                "• If the authentication tag matches, that isolated vault is unlocked in RAM.\n" +
                                "• If no tag matches, a generic failure is returned without revealing how many vaults exist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 2: Keystore & Biometric Reconciliation
                SpecSection(
                    icon = Icons.Default.Fingerprint,
                    title = "2. Biometric Reconciliation Dilemma",
                    badgeColor = colors.emerald
                ) {
                    Text(
                        text = "Biometric sensors (fingerprint/face) authenticate binary identity, NOT intent. If biometrics unlocked all vaults, coercion would break plausible deniability.\n" +
                                "Our Architectural Resolution:\n" +
                                "• Biometrics can only be bound to AT MOST ONE designated 'everyday' vault (opt-in).\n" +
                                "• High-security or sensitive vaults remain strictly 'PIN-Only'.\n" +
                                "• In a coercion scenario, triggering biometrics safely routes only to the benign designated vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 3: Android Keystore Hardware Pepper
                SpecSection(
                    icon = Icons.Default.Memory,
                    title = "3. Hardware Keystore Hardware Pepper",
                    badgeColor = colors.primaryGlow
                ) {
                    Text(
                        text = "The PBKDF2 output is passed through HMAC-SHA256 using a key held in the Android Keystore. Copying the database alone is not enough to test PINs offline. This does not protect against an attacker who can run code as this app on the device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 4: File Blobs & Metadata Oblivion
                SpecSection(
                    icon = Icons.Default.Storage,
                    title = "4. Randomized UUID Blobs & Metadata Encryption",
                    badgeColor = colors.violet
                ) {
                    Text(
                        text = "• Vault files are stored strictly in private internal app storage (/data/data/com.example/files/vault_blobs/).\n" +
                                "• Filenames on disk are randomized UUIDs without extensions (e.g., e7b92...blob).\n" +
                                "• Original filenames (e.g. 'Contract.pdf'), MIME types, and notes are encrypted with AES-256-GCM inside the database. A file manager sees only opaque random blobs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Section 5: Secure Wipe & Flash Wear-Leveling Reality
                SpecSection(
                    icon = Icons.Default.Warning,
                    title = "5. Secure Deletion & NAND Wear-Leveling",
                    badgeColor = colors.rose
                ) {
                    Text(
                        text = "• Implementation: 3-pass DoD 5220.22-M overwrite (random bytes, complement 0x55, zero-fill) + FileDescriptor.sync() flush + directory entry scrambling.\n" +
                                "• Wear-Leveling Limitation: Modern UFS/eMMC flash controllers use out-of-place writes to maximize chip lifespan. A user-space overwrite writes to new physical blocks, while old blocks await TRIM garbage collection.\n" +
                                "• Recommendation: To achieve absolute zero-remnance, record audio or take photos directly inside CipherVault rather than importing from public gallery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                ElevatedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "I Understand the Security Model",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecSection(
    icon: ImageVector,
    title: String,
    badgeColor: Color,
    content: @Composable () -> Unit
) {
    val colors = VaultTheme.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }
            content()
        }
    }
}
