package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VaultTheme

/**
 * Custom precision-engineered geometric vector iconography for CipherVault's tactical Navy Blue aesthetic.
 */
object VaultIcons {

    /** Armored hexagonal cryptographic shield with precision diamond core. */
    val ShieldCore: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultShieldCore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer armored shield silhouette
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.2f)
                lineTo(20f, 5.6f)
                lineTo(20f, 11.8f)
                curveTo(20f, 16.7f, 16.6f, 20.5f, 12f, 22f)
                curveTo(7.4f, 20.5f, 4f, 16.7f, 4f, 11.8f)
                lineTo(4f, 5.6f)
                close()
            }
            // Inner geometric facet ring
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6.2f)
                lineTo(16.2f, 10.4f)
                lineTo(12f, 14.6f)
                lineTo(7.8f, 10.4f)
                close()
            }
            // Precision keyhole core + stem
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(12f, 9.1f)
                arcTo(1.3f, 1.3f, 0f, true, true, 11.99f, 9.1f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 14.6f)
                lineTo(12f, 17.8f)
            }
        }.build()
    }

    /** Precision octagonal lock node with reinforced double shackle. */
    val LockNode: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultLockNode",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Shackle
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 10f)
                lineTo(8f, 7.2f)
                curveTo(8f, 4.9f, 9.8f, 3.2f, 12f, 3.2f)
                curveTo(14.2f, 3.2f, 16f, 4.9f, 16f, 7.2f)
                lineTo(16f, 10f)
            }
            // Chamfered armored body
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.8f, 10f)
                lineTo(17.2f, 10f)
                lineTo(19.5f, 12.3f)
                lineTo(19.5f, 18.7f)
                lineTo(17.2f, 21f)
                lineTo(6.8f, 21f)
                lineTo(4.5f, 18.7f)
                lineTo(4.5f, 12.3f)
                close()
            }
            // Keyhole laser slot
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 14f)
                lineTo(12f, 17.2f)
            }
        }.build()
    }

    /** Precision hex-core tactical settings gear. */
    val SettingsHex: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultSettingsHex",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer hexagon
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(20.2f, 7.25f)
                lineTo(20.2f, 16.75f)
                lineTo(12f, 21.5f)
                lineTo(3.8f, 16.75f)
                lineTo(3.8f, 7.25f)
                close()
            }
            // Inner precision rotor ring
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 8.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 8.5f)
                close()
            }
            // 4 cardinal calibration ticks
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5.2f); lineTo(12f, 6.8f)
                moveTo(12f, 17.2f); lineTo(12f, 18.8f)
                moveTo(6.2f, 12f); lineTo(7.8f, 12f)
                moveTo(16.2f, 12f); lineTo(17.8f, 12f)
            }
        }.build()
    }

    /** Cryptographic key rotation icon for credential reset. */
    val KeyRotate: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultKeyRotate",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Orbital rotation arc
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 11.5f)
                curveTo(4.5f, 7.1f, 8.1f, 3.6f, 12.5f, 3.8f)
                curveTo(15.7f, 4f, 18.4f, 5.9f, 19.6f, 8.6f)
                moveTo(20.2f, 4.8f)
                lineTo(19.8f, 8.8f)
                lineTo(15.8f, 8.2f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.8f, 12.5f)
                curveTo(19.5f, 16.9f, 15.9f, 20.4f, 11.5f, 20.2f)
                curveTo(8.3f, 20f, 5.6f, 18.1f, 4.4f, 15.4f)
            }
            // Key emblem inside
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.2f, 9.8f)
                arcTo(2.2f, 2.2f, 0f, true, true, 10.19f, 9.8f)
                close()
                moveTo(12.2f, 12f)
                lineTo(16.6f, 12f)
                moveTo(15.2f, 12f)
                lineTo(15.2f, 14.2f)
            }
        }.build()
    }

    /** Precision radar-dial auto-lock chrono icon. */
    val ChronoLock: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultChronoLock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 3.5f, 12f)
            }
            // Dashed radar sweep quadrant
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5.2f, 6.8f)
                lineTo(6.3f, 5.8f)
                moveTo(8.3f, 4.4f)
                lineTo(9.5f, 3.9f)
            }
            // Precision clock hands
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7.5f)
                lineTo(12f, 12.2f)
                lineTo(15.4f, 14.2f)
            }
        }.build()
    }

    /** Tactical optical camera reticle for Intruder Selfie. */
    val IntruderLens: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultIntruderLens",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 4 corner scanner brackets
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f); lineTo(4f, 4f); lineTo(8f, 4f)
                moveTo(16f, 4f); lineTo(20f, 4f); lineTo(20f, 8f)
                moveTo(20f, 16f); lineTo(20f, 20f); lineTo(16f, 20f)
                moveTo(8f, 20f); lineTo(4f, 20f); lineTo(4f, 16f)
            }
            // Optical eye silhouette
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 12f)
                curveTo(8.2f, 9.2f, 10.1f, 8.2f, 12f, 8.2f)
                curveTo(13.9f, 8.2f, 15.8f, 9.2f, 17.5f, 12f)
                curveTo(15.8f, 14.8f, 13.9f, 15.8f, 12f, 15.8f)
                curveTo(10.1f, 15.8f, 8.2f, 14.8f, 6.5f, 12f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.3f)
                arcTo(1.7f, 1.7f, 0f, true, true, 11.99f, 10.3f)
                close()
            }
        }.build()
    }

    /** Biometric ridge scanner inside corner reticles. */
    val BiometricScan: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultBiometricScan",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Corner scan brackets
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 7.5f); lineTo(3.5f, 3.5f); lineTo(7.5f, 3.5f)
                moveTo(16.5f, 3.5f); lineTo(20.5f, 3.5f); lineTo(20.5f, 7.5f)
                moveTo(20.5f, 16.5f); lineTo(20.5f, 20.5f); lineTo(16.5f, 20.5f)
                moveTo(7.5f, 20.5f); lineTo(3.5f, 20.5f); lineTo(3.5f, 16.5f)
            }
            // Concentric biometric fingerprint arcs
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.8f, 12.2f)
                curveTo(7.8f, 9.6f, 9.7f, 7.6f, 12f, 7.6f)
                curveTo(14.3f, 7.6f, 16.2f, 9.6f, 16.2f, 12.2f)
                curveTo(16.2f, 14.3f, 15.6f, 15.8f, 14.7f, 16.8f)
                moveTo(10f, 12.3f)
                curveTo(10f, 10.9f, 10.9f, 9.9f, 12f, 9.9f)
                curveTo(13.1f, 9.9f, 14f, 10.9f, 14f, 12.3f)
                curveTo(14f, 14.2f, 13.1f, 15.9f, 11.7f, 17f)
                moveTo(12f, 12.2f)
                curveTo(12f, 13.8f, 11.1f, 15.2f, 9.5f, 16.2f)
            }
        }.build()
    }

    /** Stealth disguise prism mask icon. */
    val StealthMask: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultStealthMask",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 8.2f)
                lineTo(12f, 4.5f)
                lineTo(20.5f, 8.2f)
                lineTo(19.2f, 15.4f)
                lineTo(12f, 19.8f)
                lineTo(4.8f, 15.4f)
                close()
            }
            // Tactical visor slits
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.4f, 11.4f)
                lineTo(10.4f, 12.2f)
                moveTo(16.6f, 11.4f)
                lineTo(13.6f, 12.2f)
                moveTo(12f, 4.8f)
                lineTo(12f, 19.4f)
            }
        }.build()
    }

    /** Kinetic panic-hide icon (phone with twin motion-wave arcs). */
    val PanicGesture: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultPanicGesture",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Tilted device chassis
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 5.2f)
                lineTo(15.6f, 7.1f)
                lineTo(13.2f, 18.8f)
                lineTo(6.8f, 16.9f)
                close()
            }
            // Left kinetic wave
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.8f, 8.2f)
                curveTo(3.2f, 10.2f, 3.0f, 12.8f, 4.1f, 15.0f)
            }
            // Right kinetic double waves
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(18.0f, 8.6f)
                curveTo(19.6f, 10.6f, 19.7f, 13.4f, 18.3f, 15.6f)
                moveTo(20.6f, 7.2f)
                curveTo(22.4f, 9.9f, 22.5f, 13.7f, 20.8f, 16.8f)
            }
        }.build()
    }

    /** Layered prism palette icon for Appearance theme selector. */
    val ThemePrism: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultThemePrism",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(20.5f, 8.2f)
                lineTo(12f, 13.2f)
                lineTo(3.5f, 8.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 12.6f)
                lineTo(12f, 17.6f)
                lineTo(20.5f, 12.6f)
                moveTo(3.5f, 16.4f)
                lineTo(12f, 21.2f)
                lineTo(20.5f, 16.4f)
            }
        }.build()
    }

    /** Precision cross-cut shredder bin icon for Trash Folder. */
    val ShredVault: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultShredVault",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 6.5f)
                lineTo(19.5f, 6.5f)
                moveTo(9f, 6.5f)
                lineTo(9.8f, 4f)
                lineTo(14.2f, 4f)
                lineTo(15f, 6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.4f, 19.6f)
                lineTo(16.6f, 19.6f)
                lineTo(17.5f, 6.5f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(10.2f, 10.2f); lineTo(10.5f, 16.2f)
                moveTo(13.8f, 10.2f); lineTo(13.5f, 16.2f)
            }
        }.build()
    }

    /** Hidden partition cube icon for Create Hidden Vault. */
    val HiddenPartition: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultHiddenPartition",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                lineTo(20f, 7.4f)
                lineTo(20f, 16.6f)
                lineTo(12f, 21.2f)
                lineTo(4f, 16.6f)
                lineTo(4f, 7.4f)
                close()
                moveTo(12f, 12f)
                lineTo(20f, 7.4f)
                moveTo(12f, 12f)
                lineTo(4f, 7.4f)
                moveTo(12f, 12f)
                lineTo(12f, 21.2f)
            }
        }.build()
    }

    /** Precision encrypted media frame icon. */
    val MediaFrame: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultMediaFrame",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                lineTo(19f, 4f)
                lineTo(20.5f, 5.5f)
                lineTo(20.5f, 18.5f)
                lineTo(19f, 20f)
                lineTo(5f, 20f)
                lineTo(3.5f, 18.5f)
                lineTo(3.5f, 5.5f)
                close()
                moveTo(5.5f, 17f)
                lineTo(9.8f, 12.4f)
                lineTo(13.2f, 15.6f)
                lineTo(15.6f, 13.1f)
                lineTo(18.5f, 16.5f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.5f, 8.2f)
                arcTo(1.4f, 1.4f, 0f, true, true, 15.49f, 8.2f)
                close()
            }
        }.build()
    }

    /** Precision encrypted audio spectrum icon. */
    val AudioSpectrum: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultAudioSpectrum",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 10.5f); lineTo(4f, 13.5f)
                moveTo(8f, 7f); lineTo(8f, 17f)
                moveTo(12f, 4f); lineTo(12f, 20f)
                moveTo(16f, 7.5f); lineTo(16f, 16.5f)
                moveTo(20f, 10f); lineTo(20f, 14f)
            }
        }.build()
    }

    /** Precision encrypted voice capsule icon. */
    val VoiceCapsule: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultVoiceCapsule",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6.2f)
                curveTo(9f, 4.4f, 10.3f, 3.2f, 12f, 3.2f)
                curveTo(13.7f, 3.2f, 15f, 4.4f, 15f, 6.2f)
                lineTo(15f, 11.8f)
                curveTo(15f, 13.6f, 13.7f, 14.8f, 12f, 14.8f)
                curveTo(10.3f, 14.8f, 9f, 13.6f, 9f, 11.8f)
                close()
                moveTo(6f, 11.5f)
                curveTo(6f, 15.1f, 8.7f, 17.8f, 12f, 17.8f)
                curveTo(15.3f, 17.8f, 18f, 15.1f, 18f, 11.5f)
                moveTo(12f, 17.8f)
                lineTo(12f, 20.8f)
                moveTo(9f, 20.8f)
                lineTo(15f, 20.8f)
            }
        }.build()
    }

    /** Precision encrypted cipher note pad icon. */
    val CipherNote: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultCipherNote",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 3.5f)
                lineTo(15.5f, 3.5f)
                lineTo(19.5f, 7.5f)
                lineTo(19.5f, 20.5f)
                lineTo(5.5f, 20.5f)
                close()
                moveTo(15f, 3.5f)
                lineTo(15f, 8f)
                lineTo(19.5f, 8f)
                moveTo(8.5f, 11.5f)
                lineTo(16f, 11.5f)
                moveTo(8.5f, 15f)
                lineTo(14.5f, 15f)
            }
        }.build()
    }

    /** Precision encrypted file transfer vault icon. */
    val EncryptedFile: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultEncryptedFile",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3.5f)
                lineTo(14.5f, 3.5f)
                lineTo(19.5f, 8.5f)
                lineTo(19.5f, 20.5f)
                lineTo(5f, 20.5f)
                close()
                moveTo(14f, 3.5f)
                lineTo(14f, 9f)
                lineTo(19.5f, 9f)
                moveTo(12f, 16.8f)
                lineTo(12f, 11.2f)
                moveTo(9.4f, 13.6f)
                lineTo(12f, 11f)
                lineTo(14.6f, 13.6f)
            }
        }.build()
    }

    /** Precision display-shield icon representing screenshot, recording, and virtual display blocking. */
    val ScreenShield: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaultScreenShield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Outer display frame
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 5.5f)
                curveTo(3.5f, 4.4f, 4.4f, 3.5f, 5.5f, 3.5f)
                lineTo(18.5f, 3.5f)
                curveTo(19.6f, 3.5f, 20.5f, 4.4f, 20.5f, 5.5f)
                lineTo(20.5f, 15.5f)
                curveTo(20.5f, 16.6f, 19.6f, 17.5f, 18.5f, 17.5f)
                lineTo(5.5f, 17.5f)
                curveTo(4.4f, 17.5f, 3.5f, 16.6f, 3.5f, 15.5f)
                close()
            }
            // Stand base
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(8.5f, 20.5f)
                lineTo(15.5f, 20.5f)
                moveTo(12f, 17.5f)
                lineTo(12f, 20.5f)
            }
            // Inner privacy eye arc + slash blocking capture
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.2f, 10.5f)
                curveTo(8.5f, 8.4f, 10.2f, 7.6f, 12f, 7.6f)
                curveTo(13.8f, 7.6f, 15.5f, 8.4f, 16.8f, 10.5f)
                curveTo(15.5f, 12.6f, 13.8f, 13.4f, 12f, 13.4f)
                curveTo(10.2f, 13.4f, 8.5f, 12.6f, 7.2f, 10.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7.8f, 14.2f)
                lineTo(16.2f, 6.8f)
            }
        }.build()
    }
}

/**
 * Advanced precision-framed icon badge with directional luminous border and depth gradient.
 */
@Composable
fun AdvancedIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 21.dp,
    cornerRadius: Dp = 12.dp,
    contentDescription: String? = null
) {
    val colors = VaultTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = Brush.linearGradient(
        colors = if (colors.isDark) {
            listOf(
                tint.copy(alpha = 0.24f),
                colors.surfaceVariant.copy(alpha = 0.85f),
                tint.copy(alpha = 0.08f)
            )
        } else {
            listOf(
                tint.copy(alpha = 0.16f),
                tint.copy(alpha = 0.06f)
            )
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            tint.copy(alpha = if (colors.isDark) 0.72f else 0.45f),
            tint.copy(alpha = if (colors.isDark) 0.18f else 0.14f)
        )
    )

    Box(
        modifier = modifier
            .size(containerSize)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
