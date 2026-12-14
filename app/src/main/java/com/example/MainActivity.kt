package com.example

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFolderUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.crypto.CryptoManager
import com.example.data.VaultItemType
import com.example.disguise.CalculatorSkinScreen
import com.example.disguise.DisguiseManager
import com.example.disguise.DisguiseSettingsDialog
import com.example.disguise.DisguiseSetupDialog
import com.example.disguise.DisguiseSkin
import com.example.disguise.FlashlightSkinScreen
import com.example.disguise.NotesSkinScreen
import com.example.security.PanicSensorController
import com.example.security.ScreenProtectionManager
import com.example.ui.MainViewModel
import com.example.ui.info.OnboardingCarouselDialog
import com.example.ui.info.SecurityWhitepaperDialog
import com.example.ui.login.PinLoginScreen
import com.example.ui.theme.CipherVaultTheme
import com.example.ui.theme.VaultTheme
import com.example.ui.vault.CreateVaultDialog
import com.example.ui.vault.IntruderAlertDialog
import com.example.ui.vault.IntruderLogsDialog
import com.example.ui.vault.ItemDetailDialog
import com.example.ui.vault.ItemViewerDialog
import com.example.ui.vault.ResetCredentialsDialog
import com.example.ui.vault.SecureNoteDialog
import com.example.ui.vault.TrashScreen
import com.example.ui.vault.VaultDashboardScreen
import com.example.ui.vault.VaultSettingsDialog
import com.example.ui.vault.VaultSettingsScreen
import com.example.ui.vault.VoiceRecordDialog

/**
 * Custom SAF Contract that creates a document with a precise MIME type and suggested title.
 */
class DynamicCreateDocumentContract : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent {
        val (fileName, mimeType) = input
        return Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(if (mimeType.isNotBlank() && mimeType != "*/*") mimeType else "*/*")
            .putExtra(Intent.EXTRA_TITLE, fileName)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (intent == null || resultCode != Activity.RESULT_OK) null else intent.data
    }
}

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScreenProtectionManager.applyToActivity(this, ScreenProtectionManager.isEnabled(this))
        if (DisguiseManager.isDisguiseEnabled(this)) {
            val persistedSkin = DisguiseManager.getActiveSkin(this)
            applyRecentsTaskDescription(this, persistedSkin, persistedSkin.brandColor.toArgb())
        }
        enableEdgeToEdge()
        setContent {
            val appearanceMode by viewModel.appearanceMode.collectAsState()
            CipherVaultTheme(appearanceMode = appearanceMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VaultAppContent(
                        viewModel = viewModel,
                        activity = this
                    )
                }
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        viewModel.recordUserInteraction()
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        viewModel.recordUserInteraction()
        return super.dispatchKeyEvent(event)
    }

    private fun activateRecentsCoverNow() {
        viewModel.activateRecentsDisguiseCover()
        Snapshot.sendApplyNotifications()
        if (!viewModel.isFirstLaunchSetup.value) {
            val disguiseSkin = viewModel.resolveRecentsDisguiseSkin()
            applyRecentsTaskDescription(this, disguiseSkin, disguiseSkin.brandColor.toArgb())
        }
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (!isTopResumedActivity && !isChangingConfigurations && !viewModel.isAwaitingExternalResult.value) {
            activateRecentsCoverNow()
        } else if (isTopResumedActivity) {
            viewModel.clearRecentsDisguiseCover()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isChangingConfigurations && !viewModel.isAwaitingExternalResult.value) {
            activateRecentsCoverNow()
        }
    }

    override fun onPause() {
        if (!isChangingConfigurations && !viewModel.isAwaitingExternalResult.value) {
            activateRecentsCoverNow()
        }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            activateRecentsCoverNow()
            viewModel.onActivityStopped()
            if (!viewModel.isAwaitingExternalResult.value) {
                DisguiseManager.syncLauncherAliasIfNeeded(this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (DisguiseManager.isDisguiseEnabled(this)) {
            val persistedSkin = DisguiseManager.getActiveSkin(this)
            applyRecentsTaskDescription(this, persistedSkin, persistedSkin.brandColor.toArgb())
        }
        viewModel.clearRecentsDisguiseCover()
        viewModel.recordUserInteraction()
        viewModel.onActivityResumed()
    }
}

private fun applyRecentsTaskDescription(
    activity: Activity,
    skin: DisguiseSkin,
    fallbackAccentArgb: Int
) {
    val appTitle = skin.appLabel
    activity.title = appTitle
    try {
        val iconRes = skin.mipmapResId
        val brandColor = if (skin != DisguiseSkin.VAULT) skin.brandColor.toArgb() else fallbackAccentArgb
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.setTaskDescription(
                ActivityManager.TaskDescription.Builder()
                    .setLabel(appTitle)
                    .setIcon(iconRes)
                    .setPrimaryColor(brandColor)
                    .build()
            )
        } else {
            val drawable = ContextCompat.getDrawable(activity, iconRes)
                ?: ContextCompat.getDrawable(activity, skin.iconResId)
            val bmp = if (drawable != null) {
                val size = 96
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            } else {
                BitmapFactory.decodeResource(activity.resources, skin.iconResId)
            }
            @Suppress("DEPRECATION")
            activity.setTaskDescription(
                ActivityManager.TaskDescription(appTitle, bmp, brandColor)
            )
        }
    } catch (_: Throwable) {}
}

@Composable
private fun RecentsDisguiseCoverScreen(skin: DisguiseSkin) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("recents_disguise_cover")
    ) {
        when (skin) {
            DisguiseSkin.NOTES -> NotesSkinScreen(onSecretUnlockTriggered = {})
            DisguiseSkin.FLASHLIGHT -> FlashlightSkinScreen(onSecretUnlockTriggered = {})
            else -> CalculatorSkinScreen(onSecretUnlockTriggered = {})
        }
    }
}

@Composable
fun VaultAppContent(
    viewModel: MainViewModel,
    activity: FragmentActivity
) {
    val activeSession by viewModel.activeSession.collectAsState()
    val enteredPin by viewModel.enteredPin.collectAsState()
    val loginError by viewModel.loginError.collectAsState()
    val isBiometricAvailable by viewModel.isBiometricAvailable.collectAsState()
    val biometricStatus by viewModel.biometricStatus.collectAsState()
    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val isFirstLaunchSetup by viewModel.isFirstLaunchSetup.collectAsState()
    val setupStep by viewModel.setupStep.collectAsState()
    val credentialType by viewModel.credentialType.collectAsState()
    val vaultItems by viewModel.vaultItems.collectAsState()
    val totalStorageBytes by viewModel.totalStorageBytes.collectAsState()
    val selectedItemForViewer by viewModel.selectedItemForViewer.collectAsState()
    val selectedItemForMenu by viewModel.selectedItemForMenu.collectAsState()
    val selectedItemForDetail by viewModel.selectedItemForDetail.collectAsState()
    val exportTargetItem by viewModel.exportTargetItem.collectAsState()
    val tempPreviewFile by viewModel.tempPreviewFile.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val showWhitepaper by viewModel.showWhitepaper.collectAsState()
    val showOnboardingCarousel by viewModel.showOnboardingCarousel.collectAsState()
    val showNoteDialog by viewModel.showNoteDialog.collectAsState()
    val showVoiceDialog by viewModel.showVoiceDialog.collectAsState()
    val showCreateVaultDialog by viewModel.showCreateVaultDialog.collectAsState()
    val createVaultInitialIsDuress by viewModel.createVaultInitialIsDuress.collectAsState()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsState()

    // New Requirements States
    val showSettingsScreen by viewModel.showSettingsScreen.collectAsState()
    val showTrashScreen by viewModel.showTrashScreen.collectAsState()
    val showResetCredentialsDialog by viewModel.showResetCredentialsDialog.collectAsState()
    val showIntruderLogsDialog by viewModel.showIntruderLogsDialog.collectAsState()
    val unreviewedIntruderCapture by viewModel.unreviewedIntruderCapture.collectAsState()
    val intruderCapturesList by viewModel.intruderCapturesList.collectAsState()
    val isIntruderSelfieEnabled by viewModel.isIntruderSelfieEnabled.collectAsState()
    val vaultTimeoutSeconds by viewModel.vaultTimeoutSeconds.collectAsState()
    val appearanceMode by viewModel.appearanceMode.collectAsState()
    val trashedItems by viewModel.trashedItems.collectAsState()
    val trashedCount by viewModel.trashedCount.collectAsState()
    val trashRetentionDays by viewModel.trashRetentionDays.collectAsState()
    val showImportDeletePrompt by viewModel.showImportDeletePrompt.collectAsState()
    val pendingImportUris by viewModel.pendingImportUris.collectAsState()
    val importTransferState by viewModel.importTransferState.collectAsState()
    val deletionProgressState by viewModel.deletionProgressState.collectAsState()
    val batchExportItems by viewModel.batchExportItems.collectAsState()

    // Disguise Mode states
    val isDisguiseModeActive by viewModel.isDisguiseModeActive.collectAsState()
    val activeDisguiseSkin by viewModel.activeDisguiseSkin.collectAsState()
    val isDisguiseUnlocked by viewModel.isDisguiseUnlocked.collectAsState()
    val showDisguiseSettingsDialog by viewModel.showDisguiseSettingsDialog.collectAsState()
    val showDisguiseSetupDialog by viewModel.showDisguiseSetupDialog.collectAsState()

    // Panic / Instant-Hide Gesture states
    val isPanicShakeEnabled by viewModel.isPanicShakeEnabled.collectAsState()
    val isPanicFlipEnabled by viewModel.isPanicFlipEnabled.collectAsState()
    val panicTargetSkin by viewModel.panicTargetSkin.collectAsState()
    val panicSensitivity by viewModel.panicSensitivity.collectAsState()
    val hasAccelerometerSensor by viewModel.hasAccelerometerSensor.collectAsState()
    val isScreenProtectionEnabled by viewModel.isScreenProtectionEnabled.collectAsState()
    val isRecentsDisguiseCoverVisible by viewModel.isRecentsDisguiseCoverVisible.collectAsState()

    val recentsDisguiseSkin = when {
        activeDisguiseSkin != DisguiseSkin.VAULT -> activeDisguiseSkin
        panicTargetSkin != DisguiseSkin.VAULT -> panicTargetSkin
        else -> DisguiseSkin.CALCULATOR
    }

    // Enforce Window FLAG_SECURE dynamically (blocks screenshots, recordings, and blanks virtual displays)
    LaunchedEffect(isScreenProtectionEnabled) {
        ScreenProtectionManager.applyToActivity(activity, isScreenProtectionEnabled)
    }

    // Lifecycle-aware hardware accelerometer monitoring for Instant-Hide Panic Gestures
    val lifecycleOwner = LocalLifecycleOwner.current
    val panicSensorController = remember(activity) {
        PanicSensorController(activity) { trigger ->
            activity.runOnUiThread {
                viewModel.triggerPanicInstantHide(trigger)
            }
        }
    }
    val shouldMonitorPanic = !isFirstLaunchSetup &&
        (isPanicShakeEnabled || isPanicFlipEnabled) &&
        !(activeSession == null && isDisguiseModeActive && !isDisguiseUnlocked && activeDisguiseSkin != DisguiseSkin.VAULT)

    LaunchedEffect(isPanicShakeEnabled, isPanicFlipEnabled, panicSensitivity) {
        panicSensorController.updateConfig(
            shakeEnabled = isPanicShakeEnabled,
            flipEnabled = isPanicFlipEnabled,
            sensitivity = panicSensitivity
        )
    }

    DisposableEffect(lifecycleOwner, shouldMonitorPanic) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (shouldMonitorPanic) panicSensorController.start()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    panicSensorController.stop()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (shouldMonitorPanic && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            panicSensorController.start()
        } else {
            panicSensorController.stop()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            panicSensorController.stop()
        }
    }

    val colors = VaultTheme.colors

    LaunchedEffect(
        isDisguiseModeActive,
        activeDisguiseSkin,
        panicTargetSkin,
        isDisguiseUnlocked,
        activeSession?.vaultId,
        isRecentsDisguiseCoverVisible,
        isFirstLaunchSetup,
        colors.primaryAccent
    ) {
        val taskSkin = if (!isFirstLaunchSetup && (activeSession != null || isRecentsDisguiseCoverVisible || (isDisguiseModeActive && activeDisguiseSkin != DisguiseSkin.VAULT))) {
            recentsDisguiseSkin
        } else {
            DisguiseSkin.VAULT
        }
        applyRecentsTaskDescription(activity, taskSkin, colors.primaryAccent.toArgb())
    }

    // Single File Export Pickers
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        viewModel.setAwaitingExternalResult(false)
        if (treeUri != null) {
            viewModel.executeExportToFolder(treeUri)
        } else {
            viewModel.clearExportTarget()
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = DynamicCreateDocumentContract()
    ) { destinationUri ->
        viewModel.setAwaitingExternalResult(false)
        if (destinationUri != null) {
            viewModel.executeExportToUri(destinationUri)
        } else {
            viewModel.clearExportTarget()
        }
    }

    // Batch Export Pickers
    val batchFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        viewModel.setAwaitingExternalResult(false)
        if (treeUri != null) {
            viewModel.executeBatchExportToFolder(treeUri)
        } else {
            viewModel.clearBatchExport()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.showSnackbarMessage("Camera permission granted: Real intruder selfies enabled.")
        } else {
            viewModel.showSnackbarMessage("Camera permission denied: Real intruder selfies will be unavailable.")
        }
    }

    // Vault Import Pickers (registered at root level so they are never unregistered while the
    // system picker is active or when the Recents disguise cover mounts during onStop)
    val multiplePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        viewModel.setAwaitingExternalResult(false)
        viewModel.recordUserInteraction()
        if (uris.isNotEmpty()) {
            viewModel.onFilesSelectedForImport(uris, VaultItemType.PHOTO)
        }
    }

    val multipleDocumentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.setAwaitingExternalResult(false)
        viewModel.recordUserInteraction()
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    activity.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {}
            }
            viewModel.onFilesSelectedForImport(uris, VaultItemType.DOCUMENT)
        }
    }

    val multipleAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.setAwaitingExternalResult(false)
        viewModel.recordUserInteraction()
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    activity.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {}
            }
            viewModel.onFilesSelectedForImport(uris, VaultItemType.AUDIO)
        }
    }

    // Notes Disguise "Save as File" SAF launcher (registered at root so onStop cover cannot drop result)
    var pendingDecoyNoteContent by remember { mutableStateOf<String?>(null) }
    val decoyNoteSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destinationUri ->
        viewModel.setAwaitingExternalResult(false)
        val contentToWrite = pendingDecoyNoteContent
        pendingDecoyNoteContent = null
        if (destinationUri != null && contentToWrite != null) {
            try {
                activity.contentResolver.openOutputStream(destinationUri)?.use { os ->
                    os.write(contentToWrite.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                android.widget.Toast.makeText(activity, "Saved notes file.", android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
                android.widget.Toast.makeText(activity, "Could not save note to selected location.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Notes Disguise bulk "Save Individual Files to Folder" SAF launcher
    var pendingDecoyFolderEntries by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    val decoyNotesFolderSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        viewModel.setAwaitingExternalResult(false)
        val entriesToWrite = pendingDecoyFolderEntries
        pendingDecoyFolderEntries = null
        if (treeUri != null && !entriesToWrite.isNullOrEmpty()) {
            try {
                val rootDoc = DocumentFile.fromTreeUri(activity, treeUri)
                var savedCount = 0
                if (rootDoc != null) {
                    entriesToWrite.forEach { (fileName, content) ->
                        val doc = rootDoc.createFile("text/plain", fileName)
                        if (doc != null) {
                            activity.contentResolver.openOutputStream(doc.uri)?.use { os ->
                                os.write(content.toByteArray(Charsets.UTF_8))
                                os.flush()
                                savedCount++
                            }
                        }
                    }
                }
                val toastMsg = if (savedCount > 0) {
                    "Saved $savedCount ${if (savedCount == 1) "note" else "notes"} to folder."
                } else {
                    "Could not save notes to selected folder."
                }
                android.widget.Toast.makeText(activity, toastMsg, android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
                android.widget.Toast.makeText(activity, "Could not save notes to selected folder.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Instant non-animated disguise screen for Recent Apps switcher (unmounts vault UI and all vault dialogs)
    if (isRecentsDisguiseCoverVisible && !isFirstLaunchSetup) {
        RecentsDisguiseCoverScreen(skin = recentsDisguiseSkin)
        return
    }

    // Smooth screen transition between PIN Login, Vault Dashboard, Settings and Trash
    AnimatedContent(
        targetState = activeSession?.vaultId,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (targetState != null) {
                (fadeIn(animationSpec = tween(360, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(360, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 1.02f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                    )
            } else {
                (fadeIn(animationSpec = tween(340, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 1.03f, animationSpec = tween(340, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.96f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                    )
            }
        },
        label = "screen_transition"
    ) { activeVaultId ->
        val session = activeSession
        if (activeVaultId == null || session == null) {
            if (isDisguiseModeActive && !isDisguiseUnlocked && !isFirstLaunchSetup) {
                when (activeDisguiseSkin) {
                    DisguiseSkin.CALCULATOR -> CalculatorSkinScreen(
                        onSecretUnlockTriggered = { viewModel.triggerDisguiseUnlock() },
                        onTestPinCheck = { pin -> viewModel.unlockFromCalculator(pin) }
                    )
                    DisguiseSkin.NOTES -> NotesSkinScreen(
                        onSecretUnlockTriggered = { viewModel.triggerDisguiseUnlock() },
                        onTestPinCheck = { pin -> viewModel.unlockFromCalculator(pin) },
                        onSaveNoteAsFile = { fileName, content ->
                            pendingDecoyNoteContent = content
                            viewModel.setAwaitingExternalResult(true)
                            decoyNoteSaveLauncher.launch(fileName)
                        },
                        onSaveMultipleNotesToFolder = { entries ->
                            pendingDecoyFolderEntries = entries
                            viewModel.setAwaitingExternalResult(true)
                            decoyNotesFolderSaveLauncher.launch(null)
                        }
                    )
                    DisguiseSkin.FLASHLIGHT -> FlashlightSkinScreen(
                        onSecretUnlockTriggered = { viewModel.triggerDisguiseUnlock() }
                    )
                    DisguiseSkin.VAULT -> PinLoginScreen(
                        currentPin = enteredPin,
                        isFirstLaunchSetup = isFirstLaunchSetup,
                        setupStep = setupStep,
                        credentialType = credentialType,
                        onCredentialTypeChanged = { viewModel.setCredentialType(it) },
                        onPasswordChanged = { viewModel.onPasswordChanged(it) },
                        onPatternEntered = { viewModel.onPatternEntered(it) },
                        onPinDigitEntered = { viewModel.onPinDigitEntered(it) },
                        onPinBackspace = { viewModel.onPinBackspace() },
                        onPinClear = { viewModel.onPinClear() },
                        onSubmitPin = { viewModel.onSubmitPin() },
                        onBiometricClick = { viewModel.authenticateWithBiometrics(activity) },
                        isBiometricAvailable = isBiometricAvailable,
                        isVerifying = isAuthenticating,
                        errorMessage = loginError,
                        onShowWhitepaper = { viewModel.setShowWhitepaper(true) },
                        onOpenCarousel = { viewModel.openOnboardingCarousel() }
                    )
                }
            } else {
                PinLoginScreen(
                    currentPin = enteredPin,
                    isFirstLaunchSetup = isFirstLaunchSetup,
                    setupStep = setupStep,
                    credentialType = credentialType,
                    onCredentialTypeChanged = { viewModel.setCredentialType(it) },
                    onPasswordChanged = { viewModel.onPasswordChanged(it) },
                    onPatternEntered = { viewModel.onPatternEntered(it) },
                    onPinDigitEntered = { viewModel.onPinDigitEntered(it) },
                    onPinBackspace = { viewModel.onPinBackspace() },
                    onPinClear = { viewModel.onPinClear() },
                    onSubmitPin = { viewModel.onSubmitPin() },
                    onBiometricClick = { viewModel.authenticateWithBiometrics(activity) },
                    isBiometricAvailable = isBiometricAvailable,
                    isVerifying = isAuthenticating,
                    errorMessage = loginError,
                    onShowWhitepaper = { viewModel.setShowWhitepaper(true) },
                    onOpenCarousel = { viewModel.openOnboardingCarousel() }
                )
            }
        } else {
            if (showTrashScreen) {
                TrashScreen(
                    trashedItems = trashedItems,
                    retentionDays = trashRetentionDays,
                    vaultId = session.vaultId,
                    deletionProgressState = deletionProgressState,
                    onRetentionDaysChanged = { viewModel.setTrashRetentionDays(it) },
                    onBack = { viewModel.closeTrashScreen() },
                    onRestoreItem = { viewModel.restoreItemFromTrash(it) },
                    onPermanentlyDeleteItem = { viewModel.permanentlyDeleteItemFromTrash(it) },
                    onRestoreMultiple = { viewModel.restoreMultipleItemsFromTrash(it) },
                    onPermanentlyDeleteMultiple = { viewModel.permanentlyDeleteMultipleItemsFromTrash(it) }
                )
            } else if (showSettingsScreen) {
                VaultSettingsScreen(
                    session = session,
                    vaultTimeoutSeconds = vaultTimeoutSeconds,
                    isIntruderSelfieEnabled = isIntruderSelfieEnabled,
                    intruderCapturesCount = intruderCapturesList.size,
                    appearanceMode = appearanceMode,
                    trashedItemsCount = trashedCount,
                    trashRetentionDays = trashRetentionDays,
                    biometricStatus = biometricStatus,
                    snackbarMessage = snackbarMessage,
                    onDismissSnackbar = { viewModel.clearSnackbarMessage() },
                    onOpenBiometricEnroll = { viewModel.openBiometricEnrollment(activity) },
                    onBack = { viewModel.closeSettingsScreen() },
                    onResetCredentialsClick = { viewModel.openResetCredentialsDialog() },
                    onTimeoutChanged = { viewModel.setVaultTimeoutSeconds(it) },
                    onToggleIntruderSelfie = { viewModel.setIntruderSelfieEnabled(it) },
                    onViewIntruderCaptures = { viewModel.openIntruderLogsDialog() },
                    onToggleBiometric = { viewModel.toggleBiometricForCurrentVault(activity, it) },
                    isScreenProtectionEnabled = isScreenProtectionEnabled,
                    onToggleScreenProtection = { viewModel.setScreenProtectionEnabled(it) },
                    onOpenDisguiseMode = { viewModel.setShowDisguiseSettingsDialog(true) },
                    isPanicShakeEnabled = isPanicShakeEnabled,
                    isPanicFlipEnabled = isPanicFlipEnabled,
                    panicTargetSkin = if (activeDisguiseSkin != DisguiseSkin.VAULT) activeDisguiseSkin else panicTargetSkin,
                    panicSensitivity = panicSensitivity,
                    hasAccelerometerSensor = hasAccelerometerSensor,
                    onTogglePanicShake = { viewModel.setPanicShakeEnabled(it) },
                    onTogglePanicFlip = { viewModel.setPanicFlipEnabled(it) },
                    onPanicTargetSkinChanged = { viewModel.setPanicTargetSkin(it) },
                    onPanicSensitivityChanged = { viewModel.setPanicSensitivity(it) },
                    onTestPanicHide = { viewModel.triggerPanicInstantHide(com.example.security.PanicTriggerType.MANUAL_TEST) },
                    onAppearanceModeChanged = { viewModel.setAppearanceMode(it) },
                    onOpenTrashFolder = { viewModel.openTrashScreen() },
                    onCreateHiddenVault = { viewModel.openCreateVaultDialog(isDuress = false) },
                    onDeleteVault = { viewModel.deleteCurrentVault() },
                    onLockVault = { viewModel.lockActiveVault() }
                )
            } else {
                VaultDashboardScreen(
                    session = session,
                    items = vaultItems,
                    totalStorageBytes = totalStorageBytes,
                    selectedItemForMenu = selectedItemForMenu,
                    snackbarMessage = snackbarMessage,
                    importTransferState = importTransferState,
                    deletionProgressState = deletionProgressState,
                    onLockVault = { viewModel.lockActiveVault() },
                    onItemClick = { viewModel.openItem(it) },
                    onItemLongClick = { viewModel.selectItemForMenu(it) },
                    onClearMenuSelection = { viewModel.clearMenuSelection() },
                    onShowItemDetails = { viewModel.showItemDetails(it) },
                    onRenameItem = { item, newName -> viewModel.renameItem(item, newName) },
                    onExportItem = { viewModel.prepareExport(it) },
                    onBatchExport = { viewModel.prepareBatchExport(it) },
                    onMoveToTrash = { viewModel.moveItemToTrash(it) },
                    onBatchMoveToTrash = { viewModel.batchMoveToTrash(it) },
                    onShredItem = { viewModel.shredItem(it) },
                    onBatchShred = { viewModel.batchShred(it) },
                    onAddNoteClick = { viewModel.setShowNoteDialog(true) },
                    onRecordVoiceClick = { viewModel.setShowVoiceDialog(true) },
                    onImportUri = { uri, type -> viewModel.importUri(uri, type) },
                    onImportMultipleUris = { uris, type -> viewModel.importMultipleUris(uris, type) },
                    onFilesSelectedForImport = { uris, type -> viewModel.onFilesSelectedForImport(uris, type) },
                    onLaunchPhotoPicker = {
                        viewModel.setAwaitingExternalResult(true)
                        multiplePhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onLaunchAudioPicker = {
                        viewModel.setAwaitingExternalResult(true)
                        multipleAudioPickerLauncher.launch(
                            arrayOf(
                                "audio/*",
                                "audio/mpeg",
                                "audio/mp4",
                                "audio/wav",
                                "audio/x-wav",
                                "audio/aac",
                                "audio/flac",
                                "audio/ogg",
                                "audio/m4a"
                            )
                        )
                    },
                    onLaunchDocumentPicker = {
                        viewModel.setAwaitingExternalResult(true)
                        multipleDocumentPickerLauncher.launch(arrayOf("*/*"))
                    },
                    onOpenSettings = { viewModel.openSettingsScreen() },
                    onShowWhitepaper = { viewModel.setShowWhitepaper(true) },
                    onSetAwaitingExternalResult = { viewModel.setAwaitingExternalResult(it) },
                    onSwitchVault = { viewModel.switchVault(it) },
                    onClearSnackbar = { viewModel.clearSnackbarMessage() }
                )
            }
        }
    }

    // Intruder Alert Pop-Up Dialog ("INTRUDER" title, image, date & time below image)
    unreviewedIntruderCapture?.let { capture ->
        IntruderAlertDialog(
            capture = capture,
            onDismiss = { viewModel.dismissIntruderAlert() }
        )
    }

    // Intruder Logs Dialog
    if (showIntruderLogsDialog) {
        IntruderLogsDialog(
            captures = intruderCapturesList,
            onDismiss = { viewModel.closeIntruderLogsDialog() },
            onDeleteCapture = { viewModel.deleteIntruderCapture(it) },
            onClearAll = { viewModel.clearAllIntruderLogs() }
        )
    }

    // Reset Credentials Flow Dialog
    if (showResetCredentialsDialog) {
        activeSession?.let { session ->
            ResetCredentialsDialog(
                session = session,
                onDismiss = { viewModel.closeResetCredentialsDialog() },
                onVerifyCurrent = { entered -> viewModel.verifyCurrentCredential(entered) },
                onSubmitNewCredentials = { newCred, newType -> viewModel.submitNewCredentials(newCred, newType) }
            )
        }
    }

    // Import Deletion Confirmation Dialog
    if (showImportDeletePrompt && pendingImportUris.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissImportDeletePrompt() },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Delete Original Files?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "You are importing ${pendingImportUris.size} file(s) into your encrypted vault.\n\n" +
                            "Would you like to securely remove the unencrypted original file(s) from local device storage after importing, or keep them?",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmImport(deleteOriginals = true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.rose,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Delete Originals")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.confirmImport(deleteOriginals = false) }) {
                    Text("Keep Originals", color = colors.primaryAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Batch Export Destination Selection Dialog
    if (batchExportItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.clearBatchExport() },
            containerColor = colors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Export ${batchExportItems.size} Items",
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Choose export destination for ${batchExportItems.size} selected items in local or external storage:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryAccent.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.setAwaitingExternalResult(true)
                                batchFolderPickerLauncher.launch(null)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DriveFolderUpload, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("External Storage: Choose Folder...", fontWeight = FontWeight.Bold, color = colors.primaryAccent)
                                Text("Select any SD Card or device folder via SAF", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.executeBatchExportToInternalStorage(Environment.DIRECTORY_DOWNLOADS)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Internal Storage: Downloads", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("/storage/emulated/0/Download", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.executeBatchExportToInternalStorage(Environment.DIRECTORY_DOCUMENTS)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Internal Storage: Documents", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("/storage/emulated/0/Documents", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.clearBatchExport() }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Single Item Export Destination Choice Dialog
    exportTargetItem?.let { item ->
        val (sanitizedName, resolvedMime) = CryptoManager.resolveExportDetails(
            item.plainName,
            item.plainMimeType,
            item.entity.itemType
        )
        AlertDialog(
            onDismissRequest = { viewModel.clearExportTarget() },
            containerColor = colors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Export to Storage",
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Decrypted File: $sanitizedName",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryAccent
                    )
                    Text(
                        text = "Type: $resolvedMime • Original decrypted bytes preserved",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.emerald
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Choose your desired export destination in local or external storage:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryAccent.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.setAwaitingExternalResult(true)
                                filePickerLauncher.launch(Pair(sanitizedName, resolvedMime))
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DriveFolderUpload, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Select Destination Myself...", fontWeight = FontWeight.Bold, color = colors.primaryAccent)
                                Text("Browse & pick any folder or file location in storage", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.setAwaitingExternalResult(true)
                                folderPickerLauncher.launch(null)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DriveFolderUpload, contentDescription = null, tint = colors.violet)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Select Entire Folder Location", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Save directly into any chosen folder on device", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Quick Standard Destinations:", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))

                    val storageDestinations = listOf(
                        Triple(Environment.DIRECTORY_DOWNLOADS, "Downloads (/storage/emulated/0/Download)", Icons.Default.Download),
                        Triple(Environment.DIRECTORY_DOCUMENTS, "Documents (/storage/emulated/0/Documents)", Icons.Default.Description),
                        Triple(Environment.DIRECTORY_PICTURES, "Pictures (/storage/emulated/0/Pictures)", Icons.Default.Image),
                        Triple(Environment.DIRECTORY_MOVIES, "Movies (/storage/emulated/0/Movies)", Icons.Default.VideoFile),
                        Triple(Environment.DIRECTORY_MUSIC, "Music (/storage/emulated/0/Music)", Icons.Default.AudioFile)
                    )

                    storageDestinations.forEach { (dir, label, icon) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { viewModel.executeExportToInternalStorage(dir) }
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = icon, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(label.substringBefore(" ("), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                                    Text(label.substringAfter(" (").substringBefore(")"), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.clearExportTarget() }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Media and Item Viewer Dialog
    selectedItemForViewer?.let { item ->
        ItemViewerDialog(
            item = item,
            tempPreviewFile = tempPreviewFile,
            onDismiss = { viewModel.closeItemViewer() },
            onShowDetails = {
                viewModel.closeItemViewer()
                viewModel.showItemDetails(item)
            },
            onExportItem = {
                viewModel.closeItemViewer()
                viewModel.prepareExport(item)
            },
            onShredItem = { viewModel.shredItem(item) },
            onRepairAudio = { viewModel.repairAudioItem(it) },
            onSaveEditedPhoto = { editedItem, editedBitmap, saveAsCopy ->
                viewModel.saveEditedPhoto(editedItem, editedBitmap, saveAsCopy)
            },
            onSaveEditedDocument = { editedItem, newContent, saveAsCopy ->
                viewModel.saveEditedDocument(editedItem, newContent, saveAsCopy)
            }
        )
    }

    // Cryptographic Item Metadata Details Dialog
    selectedItemForDetail?.let { item ->
        ItemDetailDialog(
            item = item,
            tempPreviewFile = tempPreviewFile,
            onDismiss = { viewModel.dismissItemDetails() },
            onShredItem = { viewModel.shredItem(item) },
            onExportItem = {
                viewModel.dismissItemDetails()
                viewModel.prepareExport(item)
            }
        )
    }

    if (showOnboardingCarousel) {
        val hasCameraPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            activity,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        OnboardingCarouselDialog(
            onDismiss = {
                viewModel.dismissOnboardingCarousel()
                if (!hasCameraPermission) {
                    cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                }
            },
            onCompleteSetup = {
                viewModel.dismissOnboardingCarousel()
                if (!hasCameraPermission) {
                    cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                }
            },
            onRequestCameraPermission = {
                cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
            },
            isCameraPermissionGranted = hasCameraPermission
        )
    }

    if (showWhitepaper) {
        SecurityWhitepaperDialog(
            onDismiss = { viewModel.setShowWhitepaper(false) }
        )
    }

    if (showNoteDialog) {
        SecureNoteDialog(
            onDismiss = { viewModel.setShowNoteDialog(false) },
            onSave = { title, content -> viewModel.addSecureNote(title, content) }
        )
    }

    if (showVoiceDialog) {
        VoiceRecordDialog(
            onDismiss = { viewModel.setShowVoiceDialog(false) },
            onSaveRecording = { title, file -> viewModel.saveVoiceRecording(title, file) },
            onSetAwaitingExternalResult = { viewModel.setAwaitingExternalResult(it) }
        )
    }

    if (showCreateVaultDialog) {
        CreateVaultDialog(
            initialIsDuress = createVaultInitialIsDuress,
            onDismiss = { viewModel.setShowCreateVaultDialog(false) },
            onCreate = { name, pin, color, isDuress ->
                viewModel.createNewVault(name, pin, color, isDuress)
            }
        )
    }

    if (showSettingsDialog) {
        activeSession?.let { session ->
            VaultSettingsDialog(
                session = session,
                onDismiss = { viewModel.setShowSettingsDialog(false) },
                onToggleBiometric = { viewModel.toggleBiometricForCurrentVault(activity, it) },
                onCreateNewVault = { isDuress -> viewModel.openCreateVaultDialog(isDuress) },
                onOpenDisguiseSettings = { viewModel.setShowDisguiseSettingsDialog(true) },
                onDeleteVault = { viewModel.deleteCurrentVault() },
                onLockVault = { viewModel.lockActiveVault() }
            )
        }
    }

    if (showDisguiseSettingsDialog) {
        DisguiseSettingsDialog(
            onDismiss = { viewModel.setShowDisguiseSettingsDialog(false) },
            onSkinApplied = { skin, enabled ->
                viewModel.setDisguiseSkin(skin, enabled)
            }
        )
    }

    if (showDisguiseSetupDialog) {
        DisguiseSetupDialog(
            onDismiss = { viewModel.setShowDisguiseSetupDialog(false) },
            onSkinSelected = { skin ->
                viewModel.setDisguiseSkin(skin, true)
                viewModel.setShowDisguiseSetupDialog(false)
            }
        )
    }
}
