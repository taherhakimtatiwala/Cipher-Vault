package com.example.ui.info

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.VaultTheme
import kotlinx.coroutines.launch

data class CarouselSlide(
    val badge: String,
    val icon: ImageVector,
    val tintColor: Color,
    val title: String,
    val subtitle: String,
    val points: List<String>
)

@Composable
fun OnboardingCarouselDialog(
    onDismiss: () -> Unit,
    onCompleteSetup: () -> Unit,
    onRequestCameraPermission: () -> Unit = {},
    isCameraPermissionGranted: Boolean = false
) {
    val colors = VaultTheme.colors
    val slides = listOf(
        CarouselSlide(
            badge = "SETUP GUIDE",
            icon = Icons.Default.Lock,
            tintColor = colors.primaryAccent,
            title = "Fresh Install: Primary Vault Setup",
            subtitle = "Step-by-step setup guide for your primary secure vault upon installation.",
            points = listOf(
                "Step 1: Choose PIN, alphanumeric Password, or Pattern lock on the setup screen and confirm it twice.",
                "Step 2: Your primary vault is initialized with military-grade AES-256-GCM encryption and zero-knowledge keys.",
                "Step 3: Biometric authentication (Fingerprint / Face) links to this vault for instant secure access.",
                "Automatic Auto-Lock: By default, the vault automatically locks itself after 40 seconds of inactivity, wiping keys from memory even if you forget to lock.",
                "Lockout Time Preference: You can customize your auto-lock duration anywhere between 40 seconds and 120 seconds anytime by opening Vault Settings (gear icon) → Vault Timeout."
            )
        ),
        CarouselSlide(
            badge = "INTRUDER DEFENSE",
            icon = Icons.Default.PhotoCamera,
            tintColor = colors.rose,
            title = "Real Front-Camera Intruder Selfie",
            subtitle = "Automatic silent background capture on 3 consecutive failed unlock attempts.",
            points = listOf(
                "3-Attempt Trigger: Entering wrong vault credentials 3 consecutive times immediately captures a real front-facing camera photograph in the background.",
                "Zero Suspicion: The camera operates silently without any flash, shutter sound, or preview indication, keeping the intruder unaware.",
                "Instant Intruder Pop-Up: The moment you unlock with your valid credentials, an 'INTRUDER' alert dialog displays the real photograph with the exact date & time.",
                "Camera Permission Required: Camera access is needed solely for hardware-level security capture and is never shared or saved to public folders."
            )
        ),
        CarouselSlide(
            badge = "DURESS DEFENSE",
            icon = Icons.Default.Fingerprint,
            tintColor = colors.rose,
            title = "Plausible Deniability Decoy Vault",
            subtitle = "Designed for duress protection under compelled or forced inspection.",
            points = listOf(
                "In Settings, tap 'Create Hidden Vault' to configure a decoy space with a completely separate credential.",
                "If ever coerced to unlock your phone, entering your Decoy credential opens only the plausible decoy container.",
                "Observers inspect harmless decoy notes and photos with zero hint or indication that your primary vault exists."
            )
        ),
        CarouselSlide(
            badge = "PLAUSIBLE DENIABILITY",
            icon = Icons.Default.VisibilityOff,
            tintColor = colors.violet,
            title = "Multi-PIN Cryptographic Isolation",
            subtitle = "Create multiple unlisted secret vaults for different confidential projects.",
            points = listOf(
                "Each vault is cryptographically isolated with its own unique salt, verifier canary, and master key.",
                "Entering any valid credential automatically routes to its matching vault without any picker or selector menu.",
                "Zero cross-contamination: database records and disk storage blobs are fully compartmentalized."
            )
        ),
        CarouselSlide(
            badge = "BATCH OPERATIONS",
            icon = Icons.Default.UploadFile,
            tintColor = colors.primaryGlow,
            title = "Multi-Item Selection & Import",
            subtitle = "Select multiple photos, videos, and documents simultaneously.",
            points = listOf(
                "Tap '+' and pick dozens of items at once with the zero-permission Android Photo Picker or File Picker.",
                "Streams are encrypted in real-time with AES-256-GCM directly into randomized UUID disk blobs.",
                "In-vault visual thumbnails are securely generated on-the-fly from decrypted frames."
            )
        ),
        CarouselSlide(
            badge = "DECRYPTED EXPORT",
            icon = Icons.Default.Download,
            tintColor = colors.primaryAccent,
            title = "Decrypted Export to Any Path",
            subtitle = "Preserved image previews, correct extensions, and zero blank thumbnails.",
            points = listOf(
                "Export decrypted files to any folder of your choice (Downloads, Pictures, Documents) or custom file target.",
                "Guaranteed MIME types and proper extensions (.jpg, .png, .mp4, .pdf) so Android Gallery renders previews immediately.",
                "Automatic media scanning notification ensures file managers and gallery apps index exported items without error."
            )
        ),
        CarouselSlide(
            badge = "ANTI-FORENSICS",
            icon = Icons.Default.DeleteSweep,
            tintColor = colors.rose,
            title = "DoD 3-Pass Shredder & Stealth Lock",
            subtitle = "Hardware-level sanitization and immediate cryptographic key zeroize.",
            points = listOf(
                "DoD 5220.22-M 3-pass shredder (random noise, complement bits, zero-fill) permanently destroys unlinked files.",
                "Toggle Keypad Scramble on the lock screen to defeat shoulder surfing and thermal PIN snooping.",
                "Immediate auto-lock when backgrounded, wiping all cryptographic master keys from device memory."
            )
        )
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val coroutineScope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Row with Skip Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.primaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CIPHER VAULT GUIDE",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            color = colors.primaryAccent
                        )
                    }

                    TextButton(onClick = {
                        onCompleteSetup()
                    }) {
                        Text(
                            text = "Skip to Setup",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                // Horizontal Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { pageIndex ->
                    val slide = slides[pageIndex]
                    CarouselSlideContent(
                        slide = slide,
                        isCameraPermissionGranted = isCameraPermissionGranted,
                        onRequestCameraPermission = onRequestCameraPermission
                    )
                }

                // Bottom Navigation & Dots Row
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pager Dots Indicator
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 20.dp)
                    ) {
                        repeat(slides.size) { idx ->
                            val isSelected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(if (isSelected) 24.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) slides[idx].tintColor
                                        else colors.outline.copy(alpha = 0.7f)
                                    )
                            )
                        }
                    }

                    // Next / Action Button
                    val isLastSlide = pagerState.currentPage == slides.size - 1
                    val activeTint = slides[pagerState.currentPage].tintColor
                    val actionContentColor = if (activeTint.luminance() > 0.45f) Color.Black else Color.White
                    Button(
                        onClick = {
                            if (isLastSlide) {
                                onCompleteSetup()
                            } else {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeTint,
                            contentColor = actionContentColor
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isLastSlide) "SET UP DEFAULT VAULT" else "CONTINUE",
                                fontWeight = FontWeight.Bold,
                                color = actionContentColor,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (isLastSlide) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = actionContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun CarouselSlideContent(
    slide: CarouselSlide,
    isCameraPermissionGranted: Boolean = false,
    onRequestCameraPermission: () -> Unit = {}
) {
    val colors = VaultTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Glowing Icon Hero Box
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(slide.tintColor.copy(alpha = 0.12f))
                .border(2.dp, slide.tintColor.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = slide.icon,
                contentDescription = null,
                tint = slide.tintColor,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Badge
        Surface(
            color = slide.tintColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = slide.badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = slide.tintColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Slide Title
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Subtitle
        Text(
            text = slide.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Feature Points Card
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                slide.points.forEach { point ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(slide.tintColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        // Camera Permission Action Card for Intruder Defense slide
        if (slide.badge == "INTRUDER DEFENSE") {
            Spacer(modifier = Modifier.height(12.dp))
            if (isCameraPermissionGranted) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.emerald.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Camera Permission Granted (Real Selfie Active)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.emerald
                        )
                    }
                }
            } else {
                Button(
                    onClick = onRequestCameraPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.rose,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Grant Camera Permission",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
