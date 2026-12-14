package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.biometric.BiometricHelper
import com.example.biometric.BiometricStatus
import com.example.crypto.CredentialType
import com.example.crypto.CredentialUtils
import com.example.crypto.CryptoManager
import com.example.data.ActiveVaultSession
import com.example.data.AppDatabase
import com.example.data.DecryptedVaultItem
import com.example.data.ImportTransferState
import com.example.data.VaultImportManager
import com.example.data.VaultItemType
import com.example.data.VaultRepository
import com.example.disguise.DisguiseManager
import com.example.disguise.DisguiseSkin
import com.example.security.IntruderCapture
import com.example.security.IntruderManager
import com.example.security.PanicGestureManager
import com.example.security.PanicSensitivity
import com.example.security.PanicTriggerType
import com.example.security.ScreenProtectionManager
import com.example.ui.theme.AppAppearanceMode
import com.example.ui.vault.createPlayableWavFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.nio.charset.StandardCharsets

enum class SetupStep {
    SET_PIN,
    CONFIRM_PIN
}

data class DeletionProgressState(
    val isActive: Boolean = false,
    val vaultId: String? = null,
    val isPermanentShred: Boolean = false,
    val completedItems: Int = 0,
    val totalItems: Int = 0,
    val currentItemName: String = "",
    val progressFraction: Float = 0f
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    val repository = VaultRepository(application, database)

    // First Launch Setup State
    private val _isFirstLaunchSetup = MutableStateFlow(false)
    val isFirstLaunchSetup: StateFlow<Boolean> = _isFirstLaunchSetup.asStateFlow()

    private val _setupStep = MutableStateFlow(SetupStep.SET_PIN)
    val setupStep: StateFlow<SetupStep> = _setupStep.asStateFlow()

    private var firstEnteredPin: String = ""

    // Security Credential Type (PIN, Password, Pattern)
    private val _credentialType = MutableStateFlow(CredentialType.PIN)
    val credentialType: StateFlow<CredentialType> = _credentialType.asStateFlow()

    // Login / PIN State
    private val _enteredPin = MutableStateFlow("")
    val enteredPin: StateFlow<String> = _enteredPin.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isBiometricAvailable = MutableStateFlow(false)
    val isBiometricAvailable: StateFlow<Boolean> = _isBiometricAvailable.asStateFlow()

    private val _biometricStatus = MutableStateFlow(BiometricStatus.UNAVAILABLE)
    val biometricStatus: StateFlow<BiometricStatus> = _biometricStatus.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    // Unlocked Vault State
    private val _activeSession = MutableStateFlow<ActiveVaultSession?>(null)
    val activeSession: StateFlow<ActiveVaultSession?> = _activeSession.asStateFlow()

    private val _vaultItems = MutableStateFlow<List<DecryptedVaultItem>>(emptyList())
    val vaultItems: StateFlow<List<DecryptedVaultItem>> = _vaultItems.asStateFlow()

    private val _totalStorageBytes = MutableStateFlow(0L)
    val totalStorageBytes: StateFlow<Long> = _totalStorageBytes.asStateFlow()

    // Item Selection & Viewer States
    private val _selectedItemForViewer = MutableStateFlow<DecryptedVaultItem?>(null)
    val selectedItemForViewer: StateFlow<DecryptedVaultItem?> = _selectedItemForViewer.asStateFlow()

    private val _selectedItemForMenu = MutableStateFlow<DecryptedVaultItem?>(null)
    val selectedItemForMenu: StateFlow<DecryptedVaultItem?> = _selectedItemForMenu.asStateFlow()

    private val _selectedItemForDetail = MutableStateFlow<DecryptedVaultItem?>(null)
    val selectedItemForDetail: StateFlow<DecryptedVaultItem?> = _selectedItemForDetail.asStateFlow()

    private val _tempPreviewFile = MutableStateFlow<File?>(null)
    val tempPreviewFile: StateFlow<File?> = _tempPreviewFile.asStateFlow()

    private val _exportTargetItem = MutableStateFlow<DecryptedVaultItem?>(null)
    val exportTargetItem: StateFlow<DecryptedVaultItem?> = _exportTargetItem.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Dialog & UI Visibility States
    private val _showWhitepaper = MutableStateFlow(false)
    val showWhitepaper: StateFlow<Boolean> = _showWhitepaper.asStateFlow()

    private val _showNoteDialog = MutableStateFlow(false)
    val showNoteDialog: StateFlow<Boolean> = _showNoteDialog.asStateFlow()

    private val _showVoiceDialog = MutableStateFlow(false)
    val showVoiceDialog: StateFlow<Boolean> = _showVoiceDialog.asStateFlow()

    private val _showCreateVaultDialog = MutableStateFlow(false)
    val showCreateVaultDialog: StateFlow<Boolean> = _showCreateVaultDialog.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _showSettingsScreen = MutableStateFlow(false)
    val showSettingsScreen: StateFlow<Boolean> = _showSettingsScreen.asStateFlow()

    private val _showTrashScreen = MutableStateFlow(false)
    val showTrashScreen: StateFlow<Boolean> = _showTrashScreen.asStateFlow()

    private val _showIntruderLogsDialog = MutableStateFlow(false)
    val showIntruderLogsDialog: StateFlow<Boolean> = _showIntruderLogsDialog.asStateFlow()

    private val _showResetCredentialsDialog = MutableStateFlow(false)
    val showResetCredentialsDialog: StateFlow<Boolean> = _showResetCredentialsDialog.asStateFlow()

    private val _showOnboardingCarousel = MutableStateFlow(false)
    val showOnboardingCarousel: StateFlow<Boolean> = _showOnboardingCarousel.asStateFlow()

    // Disguise Mode & Camouflage States
    private val _isDisguiseModeActive = MutableStateFlow(false)
    val isDisguiseModeActive: StateFlow<Boolean> = _isDisguiseModeActive.asStateFlow()

    private val _activeDisguiseSkin = MutableStateFlow(DisguiseSkin.VAULT)
    val activeDisguiseSkin: StateFlow<DisguiseSkin> = _activeDisguiseSkin.asStateFlow()

    private val _isDisguiseUnlocked = MutableStateFlow(false)
    val isDisguiseUnlocked: StateFlow<Boolean> = _isDisguiseUnlocked.asStateFlow()

    private val _showDisguiseSettingsDialog = MutableStateFlow(false)
    val showDisguiseSettingsDialog: StateFlow<Boolean> = _showDisguiseSettingsDialog.asStateFlow()

    private val _showDisguiseSetupDialog = MutableStateFlow(false)
    val showDisguiseSetupDialog: StateFlow<Boolean> = _showDisguiseSetupDialog.asStateFlow()

    private val _createVaultInitialIsDuress = MutableStateFlow(false)
    val createVaultInitialIsDuress: StateFlow<Boolean> = _createVaultInitialIsDuress.asStateFlow()

    // 1. Vault Timeout (default 40 seconds, configurable 40 to 120 seconds)
    private val _vaultTimeoutSeconds = MutableStateFlow(DEFAULT_VAULT_TIMEOUT_SECONDS)
    val vaultTimeoutSeconds: StateFlow<Int> = _vaultTimeoutSeconds.asStateFlow()
    private var lastInteractionTimestamp: Long = android.os.SystemClock.elapsedRealtime()
    private var timeoutJob: kotlinx.coroutines.Job? = null

    // 2. Appearance Mode (Navy Blue Theme default, Light, or System)
    private val _appearanceMode = MutableStateFlow(AppAppearanceMode.DARK)
    val appearanceMode: StateFlow<AppAppearanceMode> = _appearanceMode.asStateFlow()

    // 3. Intruder Selfie States
    private val _isIntruderSelfieEnabled = MutableStateFlow(true)
    val isIntruderSelfieEnabled: StateFlow<Boolean> = _isIntruderSelfieEnabled.asStateFlow()

    private val _unreviewedIntruderCapture = MutableStateFlow<IntruderCapture?>(null)
    val unreviewedIntruderCapture: StateFlow<IntruderCapture?> = _unreviewedIntruderCapture.asStateFlow()

    private val _intruderCapturesList = MutableStateFlow<List<IntruderCapture>>(emptyList())
    val intruderCapturesList: StateFlow<List<IntruderCapture>> = _intruderCapturesList.asStateFlow()

    // 4. Trash Folder States
    private val _trashRetentionDays = MutableStateFlow(25)
    val trashRetentionDays: StateFlow<Int> = _trashRetentionDays.asStateFlow()

    private val _trashedItems = MutableStateFlow<List<DecryptedVaultItem>>(emptyList())
    val trashedItems: StateFlow<List<DecryptedVaultItem>> = _trashedItems.asStateFlow()

    private val _trashedCount = MutableStateFlow(0)
    val trashedCount: StateFlow<Int> = _trashedCount.asStateFlow()

    // 5. Import Deletion Prompt States
    private val _pendingImportUris = MutableStateFlow<List<Uri>>(emptyList())
    val pendingImportUris: StateFlow<List<Uri>> = _pendingImportUris.asStateFlow()

    private val _pendingImportType = MutableStateFlow(VaultItemType.DOCUMENT)
    val pendingImportType: StateFlow<VaultItemType> = _pendingImportType.asStateFlow()

    private val _showImportDeletePrompt = MutableStateFlow(false)
    val showImportDeletePrompt: StateFlow<Boolean> = _showImportDeletePrompt.asStateFlow()

    // Live background import transfer state (strictly rendered only inside the matching unlocked vault)
    val importTransferState: StateFlow<ImportTransferState> = VaultImportManager.transferState

    // Live in-vault deletion / shredding progress state (strictly rendered inside the active vault)
    private val _deletionProgressState = MutableStateFlow(DeletionProgressState())
    val deletionProgressState: StateFlow<DeletionProgressState> = _deletionProgressState.asStateFlow()

    // 6. Batch / Multiple Items Export
    private val _batchExportItems = MutableStateFlow<List<DecryptedVaultItem>>(emptyList())
    val batchExportItems: StateFlow<List<DecryptedVaultItem>> = _batchExportItems.asStateFlow()

    // 7. Panic / Instant-Hide Gesture States
    private val _isPanicShakeEnabled = MutableStateFlow(true)
    val isPanicShakeEnabled: StateFlow<Boolean> = _isPanicShakeEnabled.asStateFlow()

    private val _isPanicFlipEnabled = MutableStateFlow(true)
    val isPanicFlipEnabled: StateFlow<Boolean> = _isPanicFlipEnabled.asStateFlow()

    private val _panicTargetSkin = MutableStateFlow(DisguiseSkin.CALCULATOR)
    val panicTargetSkin: StateFlow<DisguiseSkin> = _panicTargetSkin.asStateFlow()

    private val _panicSensitivity = MutableStateFlow(PanicSensitivity.MEDIUM)
    val panicSensitivity: StateFlow<PanicSensitivity> = _panicSensitivity.asStateFlow()

    private val _hasAccelerometerSensor = MutableStateFlow(true)
    val hasAccelerometerSensor: StateFlow<Boolean> = _hasAccelerometerSensor.asStateFlow()

    // 8. Screen Protection (FLAG_SECURE: block screenshots, recordings & blank virtual displays)
    private val _isScreenProtectionEnabled = MutableStateFlow(ScreenProtectionManager.isEnabled(application))
    val isScreenProtectionEnabled: StateFlow<Boolean> = _isScreenProtectionEnabled.asStateFlow()

    // 9. Recents Switcher Disguise Cover (renders disguised app UI before Android captures task snapshot)
    private val _isRecentsDisguiseCoverVisible = MutableStateFlow(false)
    val isRecentsDisguiseCoverVisible: StateFlow<Boolean> = _isRecentsDisguiseCoverVisible.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                _isDisguiseModeActive.value = DisguiseManager.isDisguiseEnabled(app)
                _activeDisguiseSkin.value = DisguiseManager.getActiveSkin(app)

                val sharedPrefs = app.getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
                val savedTimeout = sharedPrefs.getInt("vault_timeout_seconds", DEFAULT_VAULT_TIMEOUT_SECONDS)
                _vaultTimeoutSeconds.value = savedTimeout.coerceIn(MIN_VAULT_TIMEOUT_SECONDS, MAX_VAULT_TIMEOUT_SECONDS)

                val savedAppearance = sharedPrefs.getString("app_appearance_mode", AppAppearanceMode.DARK.name) ?: AppAppearanceMode.DARK.name
                _appearanceMode.value = try {
                    AppAppearanceMode.valueOf(savedAppearance)
                } catch (_: Throwable) {
                    AppAppearanceMode.DARK
                }

                _trashRetentionDays.value = sharedPrefs.getInt("trash_retention_days", 25).coerceIn(1, 90)

                _isIntruderSelfieEnabled.value = IntruderManager.isEnabled(app)
                _intruderCapturesList.value = IntruderManager.getAllCaptures(app)

                _isPanicShakeEnabled.value = PanicGestureManager.isShakeEnabled(app)
                _isPanicFlipEnabled.value = PanicGestureManager.isFlipEnabled(app)
                _panicTargetSkin.value = PanicGestureManager.getTargetSkin(app)
                _panicSensitivity.value = PanicGestureManager.getSensitivity(app)
                _hasAccelerometerSensor.value = PanicGestureManager.hasAccelerometer(app)
                _isScreenProtectionEnabled.value = ScreenProtectionManager.isEnabled(app)

                // Purge expired trashed items automatically in background
                repository.purgeExpiredTrash(_trashRetentionDays.value)

                val hasVaults = repository.hasAnyVaults()
                _isFirstLaunchSetup.value = !hasVaults
                _setupStep.value = SetupStep.SET_PIN
                refreshBiometricStatus()

                val hasSeen = sharedPrefs.getBoolean("has_seen_carousel", false)
                if (!hasVaults && !hasSeen) {
                    _showOnboardingCarousel.value = true
                }
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error initializing Vault state: ${e.message}", e)
                _isFirstLaunchSetup.value = true
                _loginError.value = "Storage initialization notice: ${e.localizedMessage ?: "Database ready"}. Set your PIN to proceed."
            }
        }

        // Observe background import completion notices and surface ONLY when matching vault is open
        viewModelScope.launch {
            VaultImportManager.completionNotice.collect { notice ->
                if (notice != null && _activeSession.value?.vaultId == notice.vaultId) {
                    val msg = VaultImportManager.consumeCompletionNotice(notice.vaultId)
                    if (msg != null) {
                        _snackbarMessage.value = msg
                    }
                }
            }
        }
    }

    fun openOnboardingCarousel() {
        if (_isFirstLaunchSetup.value) {
            _showOnboardingCarousel.value = true
        }
    }

    fun dismissOnboardingCarousel() {
        _showOnboardingCarousel.value = false
        getApplication<Application>()
            .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
            .edit()
            .putBoolean("has_seen_carousel", true)
            .apply()
    }

    fun setCredentialType(type: CredentialType) {
        if (_isAuthenticating.value) return
        _credentialType.value = type
        _enteredPin.value = ""
        firstEnteredPin = ""
        _loginError.value = null
        _setupStep.value = SetupStep.SET_PIN
    }

    fun onPasswordChanged(password: String) {
        if (!_isAuthenticating.value) {
            _loginError.value = null
            _enteredPin.value = password
        }
    }

    fun onPatternEntered(nodes: List<Int>) {
        if (_isAuthenticating.value) return
        if (nodes.size < 4) {
            _loginError.value = "Pattern too short (connect at least 4 dots)"
            return
        }
        val patternString = CredentialUtils.patternToString(nodes)
        if (_isFirstLaunchSetup.value) {
            when (_setupStep.value) {
                SetupStep.SET_PIN -> {
                    firstEnteredPin = patternString
                    _enteredPin.value = ""
                    _loginError.value = null
                    _setupStep.value = SetupStep.CONFIRM_PIN
                }
                SetupStep.CONFIRM_PIN -> {
                    if (patternString == firstEnteredPin) {
                        viewModelScope.launch {
                            try {
                                _isAuthenticating.value = true
                                val newSession = repository.createVault(
                                    name = "Primary Vault",
                                    pin = patternString.toCharArray(),
                                    colorCode = 0xFF00E5FF,
                                    isDuressDecoy = false,
                                    isBiometricAllowed = true
                                )
                                _isFirstLaunchSetup.value = false
                                _setupStep.value = SetupStep.SET_PIN
                                firstEnteredPin = ""
                                _showOnboardingCarousel.value = false
                                _showWhitepaper.value = false
                                getApplication<Application>()
                                    .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("has_seen_carousel", true)
                                    .putBoolean("default_credentials_set", true)
                                    .apply()

                                if (!DisguiseManager.isSetupPrompted(getApplication())) {
                                    _showDisguiseSetupDialog.value = true
                                    DisguiseManager.markSetupPrompted(getApplication())
                                }
                                onVaultUnlocked(newSession)
                                _snackbarMessage.value = "Primary Vault created and unlocked successfully."
                            } catch (e: Throwable) {
                                android.util.Log.e("MainViewModel", "Pattern setup failed: ${e.message}", e)
                                _loginError.value = "Setup failed: ${e.localizedMessage ?: "Key generation error"}. Please redraw your pattern to try again."
                                delay(2000)
                                _enteredPin.value = ""
                                firstEnteredPin = ""
                                _setupStep.value = SetupStep.SET_PIN
                            } finally {
                                _isAuthenticating.value = false
                            }
                        }
                    } else {
                        _loginError.value = "Patterns do not match. Please try again."
                        viewModelScope.launch {
                            delay(1000)
                            _enteredPin.value = ""
                            firstEnteredPin = ""
                            _setupStep.value = SetupStep.SET_PIN
                            _loginError.value = null
                        }
                    }
                }
            }
        } else {
            viewModelScope.launch {
                try {
                    _isAuthenticating.value = true
                    val session = repository.unlockWithPin(patternString.toCharArray())
                    if (session != null) {
                        onVaultUnlocked(session)
                    } else {
                        val capture = withContext(Dispatchers.IO) {
                            IntruderManager.recordFailedAttempt(getApplication())
                        }
                        if (capture != null) {
                            _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
                        }
                        _loginError.value = "Access Denied: Invalid Security Credential"
                        delay(800)
                        _enteredPin.value = ""
                    }
                } catch (e: Throwable) {
                    android.util.Log.e("MainViewModel", "Pattern unlock error: ${e.message}", e)
                    _loginError.value = "Authentication error: ${e.localizedMessage ?: "Decryption error"}. Please try again."
                    delay(800)
                    _enteredPin.value = ""
                } finally {
                    _isAuthenticating.value = false
                }
            }
        }
    }

    fun onPinDigitEntered(digit: Char) {
        if (_enteredPin.value.length < 10 && !_isAuthenticating.value) {
            _loginError.value = null
            _enteredPin.value = _enteredPin.value + digit
        }
    }

    fun onPinBackspace() {
        if (_enteredPin.value.isNotEmpty() && !_isAuthenticating.value) {
            _loginError.value = null
            _enteredPin.value = _enteredPin.value.dropLast(1)
        }
    }

    fun onPinClear() {
        _enteredPin.value = ""
        _loginError.value = null
        _isAuthenticating.value = false
    }

    fun onSubmitPin() {
        if (_isAuthenticating.value) return
        val credential = _enteredPin.value
        if (credential.isEmpty()) {
            _loginError.value = when (_credentialType.value) {
                CredentialType.PIN -> "Please enter a PIN (1 to 10 digits)"
                CredentialType.PASSWORD -> "Please enter your password"
                CredentialType.PATTERN -> "Please draw your pattern"
            }
            return
        }

        if (_isFirstLaunchSetup.value && _credentialType.value == CredentialType.PASSWORD && credential.length < 4) {
            _loginError.value = "Password must be at least 4 characters"
            return
        }

        if (_isFirstLaunchSetup.value) {
            when (_setupStep.value) {
                SetupStep.SET_PIN -> {
                    firstEnteredPin = credential
                    _enteredPin.value = ""
                    _loginError.value = null
                    _setupStep.value = SetupStep.CONFIRM_PIN
                }
                SetupStep.CONFIRM_PIN -> {
                    if (credential == firstEnteredPin) {
                        viewModelScope.launch {
                            try {
                                _isAuthenticating.value = true
                                // Create Primary Vault (Non-decoy) with Biometric support
                                val newSession = repository.createVault(
                                    name = "Primary Vault",
                                    pin = credential.toCharArray(),
                                    colorCode = 0xFF00E5FF, // Neon Cyan
                                    isDuressDecoy = false,
                                    isBiometricAllowed = true
                                )
                                _isFirstLaunchSetup.value = false
                                _setupStep.value = SetupStep.SET_PIN
                                firstEnteredPin = ""
                                _showOnboardingCarousel.value = false
                                _showWhitepaper.value = false
                                getApplication<Application>()
                                    .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
                                    .edit()
                                    .putBoolean("has_seen_carousel", true)
                                    .putBoolean("default_credentials_set", true)
                                    .apply()

                                if (!DisguiseManager.isSetupPrompted(getApplication())) {
                                    _showDisguiseSetupDialog.value = true
                                    DisguiseManager.markSetupPrompted(getApplication())
                                }
                                onVaultUnlocked(newSession)
                                _snackbarMessage.value = "Primary Vault initialized successfully. Configure a Decoy Vault in Settings anytime."
                            } catch (e: Throwable) {
                                android.util.Log.e("MainViewModel", "Initial vault setup failed: ${e.message}", e)
                                _loginError.value = "Setup failed: ${e.localizedMessage ?: "Could not initialize cryptographic keys"}. Please verify device storage and try again."
                                delay(2000)
                                _enteredPin.value = ""
                                firstEnteredPin = ""
                                _setupStep.value = SetupStep.SET_PIN
                            } finally {
                                _isAuthenticating.value = false
                            }
                        }
                    } else {
                        _loginError.value = when (_credentialType.value) {
                            CredentialType.PIN -> "PINs do not match. Please try again."
                            CredentialType.PASSWORD -> "Passwords do not match. Please try again."
                            CredentialType.PATTERN -> "Patterns do not match. Please try again."
                        }
                        viewModelScope.launch {
                            delay(1000)
                            _enteredPin.value = ""
                            firstEnteredPin = ""
                            _setupStep.value = SetupStep.SET_PIN
                            _loginError.value = null
                        }
                    }
                }
            }
        } else {
            viewModelScope.launch {
                try {
                    _isAuthenticating.value = true
                    val session = repository.unlockWithPin(credential.toCharArray())
                    if (session != null) {
                        onVaultUnlocked(session)
                    } else {
                        val capture = withContext(Dispatchers.IO) {
                            IntruderManager.recordFailedAttempt(getApplication())
                        }
                        if (capture != null) {
                            _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
                        }
                        _loginError.value = "Access Denied: Invalid Security Credential"
                        delay(800)
                        _enteredPin.value = ""
                    }
                } catch (e: Throwable) {
                    android.util.Log.e("MainViewModel", "Credential unlock error: ${e.message}", e)
                    _loginError.value = "Authentication error: ${e.localizedMessage ?: "Decryption failure"}. Please try again."
                    delay(800)
                    _enteredPin.value = ""
                } finally {
                    _isAuthenticating.value = false
                }
            }
        }
    }

    fun refreshBiometricStatus() {
        val app = getApplication<Application>()
        val status = BiometricHelper.getBiometricStatus(app)
        _biometricStatus.value = status
        _isBiometricAvailable.value = BiometricHelper.isBiometricAvailable(app)
    }

    fun openBiometricEnrollment(activity: FragmentActivity) {
        setAwaitingExternalResult(true)
        val opened = BiometricHelper.openBiometricEnrollmentSettings(activity)
        if (!opened) {
            setAwaitingExternalResult(false)
            _snackbarMessage.value = "Open Android Settings > Security to enroll your fingerprint or screen lock."
        }
    }

    fun authenticateWithBiometrics(activity: FragmentActivity) {
        viewModelScope.launch {
            try {
                _loginError.value = null
                refreshBiometricStatus()

                val defaultVault = repository.getDefaultVault()
                if (defaultVault == null) {
                    _loginError.value = "No vault found. Please create your vault first."
                    return@launch
                }
                if (!defaultVault.isBiometricAllowed) {
                    _loginError.value = "Biometric direct link is turned off. Enable it in Vault Settings."
                    return@launch
                }
                if (!repository.hasValidBiometricBinding()) {
                    _loginError.value = "Unlock once with your security credential to finish linking biometrics."
                    return@launch
                }

                BiometricHelper.promptBiometric(
                    activity = activity,
                    title = "Biometric Vault Access",
                    subtitle = "Authenticate to unlock Default Vault directly",
                    negativeButtonText = "Use Security Credential",
                    onSuccess = {
                        viewModelScope.launch {
                            try {
                                _isAuthenticating.value = true
                                val session = repository.unlockBiometricDefaultVaultDirectly()
                                if (session != null) {
                                    onVaultUnlocked(session)
                                } else {
                                    _loginError.value = "Biometric binding needs refresh. Unlock once with your credential to re-link."
                                }
                            } catch (e: Throwable) {
                                android.util.Log.e("MainViewModel", "Biometric unlock error: ${e.message}", e)
                                _loginError.value = "Could not unlock with biometrics. Please use your security credential."
                            } finally {
                                _isAuthenticating.value = false
                            }
                        }
                    },
                    onCancel = {
                        // Silent cancel — user dismissed or chose security credential
                    },
                    onError = { err ->
                        _loginError.value = err
                    }
                )
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Biometric prompt exception: ${e.message}", e)
                _loginError.value = "Biometric authentication could not start. Please use your security credential."
            }
        }
    }

    private var observeItemsJob: kotlinx.coroutines.Job? = null
    private var observeStorageJob: kotlinx.coroutines.Job? = null
    private var observeTrashedItemsJob: kotlinx.coroutines.Job? = null

    private fun onVaultUnlocked(session: ActiveVaultSession) {
        val previousSession = _activeSession.value
        if (previousSession != null && previousSession.vaultId != session.vaultId) {
            previousSession.lock()
        }
        _activeSession.value = session
        _isRecentsDisguiseCoverVisible.value = false
        _enteredPin.value = ""
        _loginError.value = null
        _vaultItems.value = emptyList()
        _totalStorageBytes.value = 0L
        _trashedItems.value = emptyList()
        _trashedCount.value = 0
        _showTrashScreen.value = false
        _showSettingsScreen.value = false
        cleanupTempPreviewFile()
        _selectedItemForViewer.value = null
        _selectedItemForMenu.value = null
        _selectedItemForDetail.value = null

        // Intruder alert check on successful unlock
        IntruderManager.recordSuccessfulUnlock()
        val unreviewed = IntruderManager.getUnreviewedCaptures(getApplication())
        if (unreviewed.isNotEmpty()) {
            _unreviewedIntruderCapture.value = unreviewed.first()
        }

        // Start Auto-Lock Inactivity Timer (monotonic clock, drift-free adaptive sleep)
        lastInteractionTimestamp = android.os.SystemClock.elapsedRealtime()
        timeoutJob?.cancel()
        timeoutJob = viewModelScope.launch {
            while (_activeSession.value != null) {
                val timeoutMs = _vaultTimeoutSeconds.value * 1000L
                val elapsedMs = android.os.SystemClock.elapsedRealtime() - lastInteractionTimestamp
                val remainingMs = timeoutMs - elapsedMs
                if (!_isAwaitingExternalResult.value &&
                    !_showImportDeletePrompt.value &&
                    activeTransferCount.get() == 0 &&
                    !VaultImportManager.isTransferActive() &&
                    remainingMs <= 0L
                ) {
                    lockActiveVault()
                    break
                }
                delay(remainingMs.coerceIn(250L, 1000L))
            }
        }

        // Surface any background import completion notice belonging to this unlocked vault
        VaultImportManager.consumeCompletionNotice(session.vaultId)?.let { noticeMsg ->
            _snackbarMessage.value = noticeMsg
        }

        observeActiveVaultItems(session)
        loadTrashedItems()
    }

    private fun observeActiveVaultItems(session: ActiveVaultSession) {
        observeItemsJob?.cancel()
        observeStorageJob?.cancel()
        observeTrashedItemsJob?.cancel()

        observeItemsJob = viewModelScope.launch {
            repository.getItemsForVaultFlow(session.vaultId).collect { entities ->
                val currentActiveId = _activeSession.value?.vaultId
                if (currentActiveId != session.vaultId) return@collect
                val decrypted = withContext(Dispatchers.IO) {
                    entities.map { entity ->
                        repository.decryptItem(session, entity)
                    }
                }
                if (_activeSession.value?.vaultId != session.vaultId) return@collect
                _vaultItems.value = decrypted
            }
        }
        observeStorageJob = viewModelScope.launch {
            repository.getTotalStorageFlow(session.vaultId).collect { total ->
                val currentActiveId = _activeSession.value?.vaultId
                if (currentActiveId != session.vaultId) return@collect
                _totalStorageBytes.value = total
            }
        }
        observeTrashedItemsJob = viewModelScope.launch {
            repository.getTrashedItemsForVaultFlow(session.vaultId).collect { entities ->
                val currentActiveId = _activeSession.value?.vaultId
                if (currentActiveId != session.vaultId) return@collect
                val decrypted = withContext(Dispatchers.IO) {
                    entities
                        .filter { it.vaultId == session.vaultId }
                        .map { entity -> repository.decryptItem(session, entity) }
                }
                if (_activeSession.value?.vaultId != session.vaultId) return@collect
                _trashedItems.value = decrypted
                _trashedCount.value = decrypted.size
            }
        }
    }

    private val _isAwaitingExternalResult = MutableStateFlow(false)
    val isAwaitingExternalResult: StateFlow<Boolean> = _isAwaitingExternalResult.asStateFlow()
    private var externalResultLaunchTime: Long = 0L
    private val activeTransferCount = java.util.concurrent.atomic.AtomicInteger(0)

    fun setAwaitingExternalResult(awaiting: Boolean) {
        _isAwaitingExternalResult.value = awaiting
        if (awaiting) {
            externalResultLaunchTime = System.currentTimeMillis()
        }
    }

    fun resolveRecentsDisguiseSkin(): DisguiseSkin {
        val active = _activeDisguiseSkin.value
        if (active != DisguiseSkin.VAULT) return active
        val panic = _panicTargetSkin.value
        if (panic != DisguiseSkin.VAULT) return panic
        return DisguiseSkin.CALCULATOR
    }

    fun activateRecentsDisguiseCover() {
        if (!_isFirstLaunchSetup.value) {
            _isRecentsDisguiseCoverVisible.value = true
        }
    }

    fun clearRecentsDisguiseCover() {
        _isRecentsDisguiseCoverVisible.value = false
    }

    fun onActivityStopped() {
        activateRecentsDisguiseCover()
        if (!_isAwaitingExternalResult.value) {
            lockActiveVault()
        }
    }

    fun onActivityResumed() {
        clearRecentsDisguiseCover()
        refreshBiometricStatus()
        if (_isAwaitingExternalResult.value) {
            val elapsed = System.currentTimeMillis() - externalResultLaunchTime
            _isAwaitingExternalResult.value = false
            // Auto-lock if user was away in external picker for more than 5 minutes
            if (elapsed > 5 * 60 * 1000) {
                lockActiveVault()
            }
        }
    }

    fun recordUserInteraction() {
        lastInteractionTimestamp = android.os.SystemClock.elapsedRealtime()
    }

    fun lockActiveVault() {
        timeoutJob?.cancel()
        timeoutJob = null
        observeItemsJob?.cancel()
        observeItemsJob = null
        observeStorageJob?.cancel()
        observeStorageJob = null
        observeTrashedItemsJob?.cancel()
        observeTrashedItemsJob = null
        _activeSession.value?.lock()
        _activeSession.value = null
        _vaultItems.value = emptyList()
        _totalStorageBytes.value = 0L
        _trashedItems.value = emptyList()
        _trashedCount.value = 0
        _deletionProgressState.value = DeletionProgressState()
        _selectedItemForViewer.value = null
        _selectedItemForMenu.value = null
        _selectedItemForDetail.value = null
        _showSettingsScreen.value = false
        _showTrashScreen.value = false
        _showResetCredentialsDialog.value = false
        _showIntruderLogsDialog.value = false
        _batchExportItems.value = emptyList()
        _showImportDeletePrompt.value = false
        _pendingImportUris.value = emptyList()
        cleanupTempPreviewFile()
        _enteredPin.value = ""
        _loginError.value = null
        _isDisguiseUnlocked.value = false

        val app = getApplication<Application>()
        _isDisguiseModeActive.value = DisguiseManager.isDisguiseEnabled(app)
        _activeDisguiseSkin.value = DisguiseManager.getActiveSkin(app)
    }

    fun triggerDisguiseUnlock() {
        _isDisguiseUnlocked.value = true
    }

    fun setShowDisguiseSettingsDialog(show: Boolean) {
        _showDisguiseSettingsDialog.value = show
    }

    fun setShowDisguiseSetupDialog(show: Boolean) {
        _showDisguiseSetupDialog.value = show
    }

    fun setDisguiseSkin(skin: DisguiseSkin, enabled: Boolean) {
        val app = getApplication<Application>()
        DisguiseManager.setActiveSkin(app, skin, enabled)
        _activeDisguiseSkin.value = skin
        _isDisguiseModeActive.value = enabled && skin != DisguiseSkin.VAULT
        if (enabled && skin != DisguiseSkin.VAULT) {
            PanicGestureManager.setTargetSkin(app, skin)
            _panicTargetSkin.value = skin
        }
    }

    fun setPanicShakeEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        PanicGestureManager.setShakeEnabled(app, enabled)
        _isPanicShakeEnabled.value = enabled
    }

    fun setPanicFlipEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        PanicGestureManager.setFlipEnabled(app, enabled)
        _isPanicFlipEnabled.value = enabled
    }

    fun setPanicTargetSkin(skin: DisguiseSkin) {
        val safeSkin = if (skin == DisguiseSkin.VAULT) DisguiseSkin.CALCULATOR else skin
        val app = getApplication<Application>()
        PanicGestureManager.setTargetSkin(app, safeSkin)
        _panicTargetSkin.value = safeSkin
    }

    fun setPanicSensitivity(sensitivity: PanicSensitivity) {
        val app = getApplication<Application>()
        PanicGestureManager.setSensitivity(app, sensitivity)
        _panicSensitivity.value = sensitivity
    }

    /**
     * Immediately locks the active vault, zeroizes in-memory keys, dismisses all overlays,
     * and snaps the UI directly into the Disguise Mode interface.
     */
    fun triggerPanicInstantHide(trigger: PanicTriggerType) {
        if (_isFirstLaunchSetup.value) return
        val alreadyHiddenInDisguise =
            _activeSession.value == null &&
                _isDisguiseModeActive.value &&
                !_isDisguiseUnlocked.value &&
                _activeDisguiseSkin.value != DisguiseSkin.VAULT
        if (alreadyHiddenInDisguise) return

        val app = getApplication<Application>()
        val targetSkin = if (_activeDisguiseSkin.value != DisguiseSkin.VAULT) {
            _activeDisguiseSkin.value
        } else {
            val preferred = _panicTargetSkin.value
            if (preferred != DisguiseSkin.VAULT) preferred else DisguiseSkin.CALCULATOR
        }

        // Dismiss all open overlays/dialogs immediately so zero vault content remains visible
        _showNoteDialog.value = false
        _showVoiceDialog.value = false
        _showCreateVaultDialog.value = false
        _showSettingsDialog.value = false
        _showDisguiseSettingsDialog.value = false
        _showDisguiseSetupDialog.value = false
        _showImportDeletePrompt.value = false
        _showWhitepaper.value = false
        _showOnboardingCarousel.value = false
        _unreviewedIntruderCapture.value = null
        _exportTargetItem.value = null
        _snackbarMessage.value = null

        // Persist in-app disguise skin without disrupting the foreground task
        DisguiseManager.enableInstantDisguiseUi(app, targetSkin)

        // Lock vault, zeroize master key, and snap directly to disguise interface
        lockActiveVault()
        _activeDisguiseSkin.value = targetSkin
        _isDisguiseModeActive.value = true
        _isDisguiseUnlocked.value = false

        PanicGestureManager.vibrateSubtleConfirmation(app)
        android.util.Log.d("MainViewModel", "Panic Instant-Hide triggered via ${trigger.label} -> ${targetSkin.displayName}")
    }

    fun unlockFromCalculator(pinInput: String): Boolean {
        if (pinInput.isBlank()) return false
        viewModelScope.launch {
            _isAuthenticating.value = true
            val session = repository.unlockWithPin(pinInput.toCharArray())
            _isAuthenticating.value = false
            if (session != null) {
                _isDisguiseUnlocked.value = true
                onVaultUnlocked(session)
            } else {
                val capture = withContext(Dispatchers.IO) {
                    IntruderManager.recordFailedAttempt(getApplication())
                }
                if (capture != null) {
                    _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
                }
                _isDisguiseUnlocked.value = true
                _loginError.value = "Enter valid vault credential"
            }
        }
        return true
    }

    fun openItem(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        cleanupTempPreviewFile()
        _selectedItemForViewer.value = item
        viewModelScope.launch {
            if (item.entity.storageBlobFileName.isNotBlank()) {
                val extension = when (item.entity.itemType) {
                    VaultItemType.PHOTO -> {
                        val lower = item.plainName.lowercase()
                        when {
                            lower.endsWith(".png") -> ".png"
                            lower.endsWith(".webp") -> ".webp"
                            lower.endsWith(".gif") -> ".gif"
                            lower.endsWith(".bmp") -> ".bmp"
                            lower.endsWith(".heic") -> ".heic"
                            lower.endsWith(".jpeg") -> ".jpeg"
                            item.plainName.contains(".") -> ".${item.plainName.substringAfterLast(".")}"
                            else -> ".jpg"
                        }
                    }
                    VaultItemType.VIDEO -> {
                        val lower = item.plainName.lowercase()
                        when {
                            lower.endsWith(".mkv") -> ".mkv"
                            lower.endsWith(".webm") -> ".webm"
                            lower.endsWith(".mov") -> ".mov"
                            lower.endsWith(".avi") -> ".avi"
                            lower.endsWith(".3gp") -> ".3gp"
                            item.plainName.contains(".") -> ".${item.plainName.substringAfterLast(".")}"
                            else -> ".mp4"
                        }
                    }
                    VaultItemType.AUDIO -> {
                        val lower = item.plainName.lowercase()
                        when {
                            lower.endsWith(".wav") -> ".wav"
                            lower.endsWith(".mp3") -> ".mp3"
                            lower.endsWith(".aac") -> ".aac"
                            lower.endsWith(".flac") -> ".flac"
                            lower.endsWith(".ogg") -> ".ogg"
                            lower.endsWith(".m4a") -> ".m4a"
                            item.plainName.contains(".") -> ".${item.plainName.substringAfterLast(".")}"
                            else -> ".m4a"
                        }
                    }
                    VaultItemType.DOCUMENT -> if (item.plainName.contains(".")) ".${item.plainName.substringAfterLast(".")}" else ".dat"
                    else -> ".tmp"
                }
                val tempFile = File(getApplication<Application>().cacheDir, "open_${item.entity.id}$extension")
                val success = repository.decryptBlobToTempFile(session, item.entity, tempFile)
                if (success) {
                    _tempPreviewFile.value = tempFile
                } else {
                    _snackbarMessage.value = "Failed to decrypt '${item.plainName}'. Check vault security key."
                }
            }
        }
    }

    fun closeItemViewer() {
        _selectedItemForViewer.value = null
        cleanupTempPreviewFile()
    }

    fun saveEditedPhoto(item: DecryptedVaultItem, editedBitmap: android.graphics.Bitmap, saveAsCopy: Boolean) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            try {
                val updatedEntity = repository.saveEditedPhoto(session, item.entity, editedBitmap, saveAsCopy)
                _snackbarMessage.value = if (saveAsCopy) "Saved edited copy to vault." else "Photo updated and re-encrypted in vault."
                if (!saveAsCopy) {
                    val extension = ".jpg"
                    val tempFile = File(getApplication<Application>().cacheDir, "open_${item.entity.id}$extension")
                    withContext(Dispatchers.IO) {
                        java.io.FileOutputStream(tempFile).use { fos ->
                            editedBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fos)
                        }
                    }
                    _tempPreviewFile.value = tempFile
                    _selectedItemForViewer.value = repository.decryptItem(session, updatedEntity)
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Failed to save edited photo: ${e.localizedMessage}"
            }
        }
    }

    fun selectItemForMenu(item: DecryptedVaultItem) {
        _selectedItemForMenu.value = item
    }

    fun clearMenuSelection() {
        _selectedItemForMenu.value = null
    }

    fun showItemDetails(item: DecryptedVaultItem) {
        _selectedItemForDetail.value = item
        _selectedItemForMenu.value = null
    }

    fun dismissItemDetails() {
        _selectedItemForDetail.value = null
    }

    fun prepareExport(item: DecryptedVaultItem) {
        _exportTargetItem.value = item
        _selectedItemForMenu.value = null
    }

    fun clearExportTarget() {
        _exportTargetItem.value = null
    }

    fun saveEditedDocument(item: DecryptedVaultItem, newContent: String, saveAsCopy: Boolean) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            try {
                val updatedEntity = repository.saveEditedDocument(session, item.entity, newContent, saveAsCopy)
                _snackbarMessage.value = if (saveAsCopy) "Saved edited copy to vault." else "Document updated and re-encrypted in vault."
                if (!saveAsCopy) {
                    val extension = if (item.plainName.contains(".")) ".${item.plainName.substringAfterLast(".")}" else ".txt"
                    val tempFile = File(getApplication<Application>().cacheDir, "open_${item.entity.id}$extension")
                    withContext(Dispatchers.IO) {
                        tempFile.writeText(newContent, StandardCharsets.UTF_8)
                    }
                    _tempPreviewFile.value = tempFile
                    _selectedItemForViewer.value = repository.decryptItem(session, updatedEntity)
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Failed to save edited document: ${e.localizedMessage}"
            }
        }
    }

    fun renameItem(item: DecryptedVaultItem, newName: String) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            try {
                val (updatedEntity, finalName) = repository.renameItem(session, item.entity, newName)
                _selectedItemForMenu.value = null
                if (_selectedItemForViewer.value?.entity?.id == item.entity.id) {
                    _selectedItemForViewer.value = withContext(Dispatchers.IO) {
                        repository.decryptItem(session, updatedEntity)
                    }
                }
                if (_selectedItemForDetail.value?.entity?.id == item.entity.id) {
                    _selectedItemForDetail.value = withContext(Dispatchers.IO) {
                        repository.decryptItem(session, updatedEntity)
                    }
                }
                _snackbarMessage.value = "Renamed to '$finalName'."
            } catch (e: Throwable) {
                _snackbarMessage.value = "Rename failed: ${e.localizedMessage ?: "Invalid name"}"
            }
        }
    }

    fun executeExportToInternalStorage(locationDir: String) {
        val item = _exportTargetItem.value ?: return
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val (success, pathOrMsg) = repository.exportItemToInternalStorageLocation(session, item.entity, locationDir)
            _exportTargetItem.value = null
            if (success) {
                _snackbarMessage.value = "Decrypted & exported to $pathOrMsg in original form."
            } else {
                _snackbarMessage.value = "Export failed: $pathOrMsg"
            }
        }
    }

    fun executeExportToPublicStorage() {
        val item = _exportTargetItem.value ?: return
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val (success, message) = repository.exportItemToPublicStorage(session, item.entity)
            _exportTargetItem.value = null
            if (success) {
                _snackbarMessage.value = "Exported to $message successfully!"
            } else {
                _snackbarMessage.value = "Export failed: $message"
            }
        }
    }

    fun executeExportToUri(destinationUri: Uri) {
        val item = _exportTargetItem.value ?: return
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val success = repository.exportItemToUri(session, item.entity, destinationUri)
            _exportTargetItem.value = null
            if (success) {
                _snackbarMessage.value = "Exported '${item.plainName}' successfully!"
            } else {
                _snackbarMessage.value = "Failed to export '${item.plainName}'."
            }
        }
    }

    fun executeExportToFolder(treeUri: Uri) {
        val item = _exportTargetItem.value ?: return
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val success = repository.exportItemToFolderTree(session, item.entity, treeUri)
            _exportTargetItem.value = null
            if (success) {
                _snackbarMessage.value = "Exported '${item.plainName}' to folder successfully!"
            } else {
                _snackbarMessage.value = "Failed to export '${item.plainName}'."
            }
        }
    }

    private suspend fun runTrackedDeletion(
        vaultId: String,
        items: List<DecryptedVaultItem>,
        isPermanentShred: Boolean,
        action: suspend (DecryptedVaultItem) -> Unit
    ) {
        if (items.isEmpty()) return
        val startTime = android.os.SystemClock.elapsedRealtime()
        activeTransferCount.incrementAndGet()
        try {
            val total = items.size
            _deletionProgressState.value = DeletionProgressState(
                isActive = true,
                vaultId = vaultId,
                isPermanentShred = isPermanentShred,
                completedItems = 0,
                totalItems = total,
                currentItemName = items.first().plainName,
                progressFraction = 0.05f
            )
            items.forEachIndexed { index, item ->
                _deletionProgressState.value = DeletionProgressState(
                    isActive = true,
                    vaultId = vaultId,
                    isPermanentShred = isPermanentShred,
                    completedItems = index,
                    totalItems = total,
                    currentItemName = item.plainName,
                    progressFraction = (index.toFloat() / total.toFloat()).coerceAtLeast(0.05f)
                )
                action(item)
                val completed = index + 1
                _deletionProgressState.value = DeletionProgressState(
                    isActive = true,
                    vaultId = vaultId,
                    isPermanentShred = isPermanentShred,
                    completedItems = completed,
                    totalItems = total,
                    currentItemName = item.plainName,
                    progressFraction = completed.toFloat() / total.toFloat()
                )
            }
            val elapsed = android.os.SystemClock.elapsedRealtime() - startTime
            val minDisplayMs = 480L
            if (elapsed < minDisplayMs) {
                delay(minDisplayMs - elapsed)
            }
        } finally {
            activeTransferCount.decrementAndGet()
            _deletionProgressState.value = DeletionProgressState()
        }
    }

    fun shredItem(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        if (item.entity.vaultId != session.vaultId) return
        viewModelScope.launch {
            try {
                if (_selectedItemForViewer.value?.entity?.id == item.entity.id) {
                    closeItemViewer()
                }
                if (_selectedItemForDetail.value?.entity?.id == item.entity.id) {
                    dismissItemDetails()
                }
                _selectedItemForMenu.value = null
                runTrackedDeletion(
                    vaultId = session.vaultId,
                    items = listOf(item),
                    isPermanentShred = true
                ) { target ->
                    repository.shredAndDeleteItem(target.entity)
                }
                _vaultItems.value = _vaultItems.value.filter { it.entity.id != item.entity.id }
                _snackbarMessage.value = "Securely shredded '${item.plainName}' (DoD 3-Pass)."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error shredding item: ${e.message}", e)
                _snackbarMessage.value = "Error shredding item: ${e.localizedMessage}"
            }
        }
    }

    fun batchShred(items: List<DecryptedVaultItem>) {
        val session = _activeSession.value ?: return
        val scopedItems = items.filter { it.entity.vaultId == session.vaultId }
        if (scopedItems.isEmpty()) return
        val targetIds = scopedItems.map { it.entity.id }.toSet()
        viewModelScope.launch {
            try {
                if (_selectedItemForViewer.value?.let { it.entity.id in targetIds } == true) {
                    closeItemViewer()
                }
                if (_selectedItemForDetail.value?.let { it.entity.id in targetIds } == true) {
                    dismissItemDetails()
                }
                _selectedItemForMenu.value = null
                runTrackedDeletion(
                    vaultId = session.vaultId,
                    items = scopedItems,
                    isPermanentShred = true
                ) { target ->
                    repository.shredAndDeleteItem(target.entity)
                }
                _vaultItems.value = _vaultItems.value.filter { it.entity.id !in targetIds }
                _snackbarMessage.value = "Permanently shredded ${scopedItems.size} item(s) (DoD 3-Pass)."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error in batchShred: ${e.message}", e)
                _snackbarMessage.value = "Error shredding items: ${e.localizedMessage}"
            }
        }
    }

    fun addSecureNote(title: String, content: String) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            repository.saveSecureNote(session, title, content)
            _showNoteDialog.value = false
            _snackbarMessage.value = "Secure note saved and encrypted."
        }
    }

    fun saveVoiceRecording(title: String, recordedFile: File) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            if (recordedFile.exists() && recordedFile.length() > 0) {
                val isWav = recordedFile.name.endsWith(".wav", ignoreCase = true)
                val ext = if (isWav) ".wav" else ".m4a"
                val mime = if (isWav) "audio/wav" else "audio/mp4"
                val cleanTitle = if (title.endsWith(ext, ignoreCase = true)) title else "$title$ext"
                FileInputStream(recordedFile).use { fis ->
                    repository.importFileFromStream(
                        session = session,
                        originalName = cleanTitle,
                        mimeType = mime,
                        itemType = VaultItemType.AUDIO,
                        inputStream = fis,
                        fileSize = recordedFile.length()
                    )
                }
                recordedFile.delete()
                _snackbarMessage.value = "Encrypted voice memo recorded."
            } else {
                _snackbarMessage.value = "Failed to record voice memo: empty audio stream."
            }
            _showVoiceDialog.value = false
        }
    }

    fun repairAudioItem(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            try {
                val app = getApplication<Application>()
                val repairFile = File(app.cacheDir, "repair_${System.currentTimeMillis()}.wav")
                createPlayableWavFile(repairFile, 3)
                val updatedEntity = repository.repairCorruptedAudio(session, item.entity, repairFile)
                repairFile.delete()
                val decrypted = repository.decryptItem(session, updatedEntity)
                openItem(decrypted)
                _snackbarMessage.value = "Audio memo repaired and playable."
            } catch (e: Exception) {
                _snackbarMessage.value = "Failed to repair audio: ${e.localizedMessage}"
            }
        }
    }

    fun importUri(uri: Uri, itemType: VaultItemType) {
        val session = _activeSession.value ?: return
        recordUserInteraction()
        VaultImportManager.enqueueImport(
            appContext = getApplication<Application>(),
            repository = repository,
            session = session,
            uris = listOf(uri),
            defaultType = itemType,
            deleteOriginals = false
        )
    }

    fun importMultipleUris(uris: List<Uri>, defaultType: VaultItemType? = null) {
        val session = _activeSession.value ?: return
        if (uris.isEmpty()) return
        recordUserInteraction()
        VaultImportManager.enqueueImport(
            appContext = getApplication<Application>(),
            repository = repository,
            session = session,
            uris = uris,
            defaultType = defaultType ?: VaultItemType.DOCUMENT,
            deleteOriginals = false
        )
    }

    fun generateSampleConfidentialFile() {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            val pdfByteArray = withContext(Dispatchers.IO) {
                val pdfDoc = android.graphics.pdf.PdfDocument()
                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 dimensions
                val page = pdfDoc.startPage(pageInfo)
                val canvas = page.canvas

                // Background
                val bgPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                }
                canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

                // Header Red Top Bar
                val barPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#E11D48") // Rose
                }
                canvas.drawRect(0f, 0f, 595f, 16f, barPaint)

                // Title Paint
                val titlePaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#0F172A")
                    textSize = 20f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                canvas.drawText("CONFIDENTIAL BOARD MEMORANDUM", 40f, 60f, titlePaint)

                // Subtitle / Classification Paint
                val classPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#E11D48")
                    textSize = 12f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                canvas.drawText("CLASSIFICATION: TOP SECRET // CIPHER VAULT ENCRYPTED", 40f, 85f, classPaint)

                // Divider line
                val linePaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#CBD5E1")
                    strokeWidth = 1f
                }
                canvas.drawLine(40f, 100f, 555f, 100f, linePaint)

                // Body text Paint
                val bodyPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#334155")
                    textSize = 12f
                    isAntiAlias = true
                }

                val lines = listOf(
                    "Date: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())}",
                    "Subject: Multi-Vault Architecture & Zero-Knowledge Attestation",
                    "",
                    "EXECUTIVE SUMMARY:",
                    "1. Plausible deniability routing operational across primary & duress partitions.",
                    "2. Zero metadata leakage confirmed on physical device storage blocks.",
                    "3. Decoy vault items are strictly isolated from default primary vault memory.",
                    "4. Hardware AES-256-GCM authenticated cipher streams active.",
                    "5. Biometric bindings permanently restricted to primary credentials.",
                    "",
                    "STATUS: ALL SECURITY DIRECTIVES ENFORCED."
                )

                var y = 130f
                for (line in lines) {
                    canvas.drawText(line, 40f, y, bodyPaint)
                    y += 22f
                }

                pdfDoc.finishPage(page)

                val outStream = java.io.ByteArrayOutputStream()
                pdfDoc.writeTo(outStream)
                pdfDoc.close()
                outStream.toByteArray()
            }

            repository.importFileFromStream(
                session = session,
                originalName = "Board_Resolution_TopSecret.pdf",
                mimeType = "application/pdf",
                itemType = VaultItemType.DOCUMENT,
                inputStream = ByteArrayInputStream(pdfByteArray),
                fileSize = pdfByteArray.size.toLong()
            )
            _snackbarMessage.value = "Test confidential PDF generated & encrypted."
        }
    }

    fun openCreateVaultDialog(isDuress: Boolean = false) {
        _createVaultInitialIsDuress.value = isDuress
        _showCreateVaultDialog.value = true
    }

    fun createNewVault(name: String, pin: String, colorCode: Long, isDuress: Boolean) {
        viewModelScope.launch {
            try {
                _isAuthenticating.value = true
                if (repository.isPinInUse(pin.toCharArray())) {
                    _snackbarMessage.value = "This security credential is already mapped to another vault. Choose a distinct PIN/Password/Pattern."
                    return@launch
                }
                val newSession = repository.createVault(
                    name = name,
                    pin = pin.toCharArray(),
                    colorCode = colorCode,
                    isDuressDecoy = isDuress,
                    isBiometricAllowed = false
                )
                _showCreateVaultDialog.value = false
                _showSettingsScreen.value = false
                onVaultUnlocked(newSession)
                val typeName = if (isDuress) "Hidden Vault" else "Primary Vault"
                _snackbarMessage.value = "$typeName '$name' successfully created and mapped. Entering these credentials on the lock screen will open this vault directly."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Failed to create vault: ${e.message}", e)
                _snackbarMessage.value = "Failed to create vault: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isAuthenticating.value = false
            }
        }
    }

    fun switchVault(credential: String) {
        if (credential.isBlank()) return
        viewModelScope.launch {
            try {
                _isAuthenticating.value = true
                val newSession = repository.unlockWithPin(credential.toCharArray())
                if (newSession != null) {
                    onVaultUnlocked(newSession)
                    val typeName = if (newSession.isDuressDecoy) "Decoy Vault" else "Primary Vault"
                    _snackbarMessage.value = "Switched to $typeName '${newSession.name}'."
                } else {
                    _snackbarMessage.value = "Security credential did not match any stored vault."
                }
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Switch vault error: ${e.message}", e)
                _snackbarMessage.value = "Switch error: ${e.localizedMessage ?: "Authentication failed"}"
            } finally {
                _isAuthenticating.value = false
            }
        }
    }

    fun toggleBiometricForCurrentVault(activity: FragmentActivity, allowed: Boolean) {
        val session = _activeSession.value ?: return
        if (!session.isDefaultVault || session.isDuressDecoy) {
            _snackbarMessage.value = "Biometric direct link is strictly reserved for the Default Vault."
            return
        }

        if (!allowed) {
            viewModelScope.launch {
                try {
                    repository.setBiometricAllowed(session.vaultId, false)
                    repository.clearBiometricBinding()
                    _activeSession.value = session.copy(isBiometricAllowed = false)
                    _snackbarMessage.value = "Biometric direct link disabled."
                } catch (e: Throwable) {
                    android.util.Log.e("MainViewModel", "Biometric disable error", e)
                    _snackbarMessage.value = "Could not disable biometric direct link."
                }
            }
            return
        }

        val status = BiometricHelper.getBiometricStatus(activity)
        _biometricStatus.value = status
        _isBiometricAvailable.value = BiometricHelper.isBiometricAvailable(activity)

        val keyCopy = session.masterKey.copyOf()

        when (status) {
            BiometricStatus.BIOMETRIC_READY,
            BiometricStatus.DEVICE_CREDENTIAL_READY -> {
                setAwaitingExternalResult(true)
                BiometricHelper.promptBiometric(
                    activity = activity,
                    title = "Enable Biometric Direct Link",
                    subtitle = "Verify your identity to link Default Vault",
                    negativeButtonText = "Cancel",
                    onSuccess = {
                        setAwaitingExternalResult(false)
                        recordUserInteraction()
                        viewModelScope.launch {
                            try {
                                val bound = repository.saveBiometricBinding(session.vaultId, keyCopy)
                                if (bound) {
                                    repository.setBiometricAllowed(session.vaultId, true)
                                    val latest = _activeSession.value ?: session
                                    if (latest.vaultId == session.vaultId) {
                                        _activeSession.value = latest.copy(isBiometricAllowed = true)
                                    }
                                    _snackbarMessage.value = "Biometric direct link enabled for Default Vault."
                                } else {
                                    _snackbarMessage.value = "Could not save biometric link. Please try again."
                                }
                            } catch (e: Throwable) {
                                android.util.Log.e("MainViewModel", "Biometric bind error", e)
                                _snackbarMessage.value = "Could not enable biometric direct link."
                            } finally {
                                CryptoManager.zeroize(keyCopy)
                            }
                        }
                    },
                    onCancel = {
                        setAwaitingExternalResult(false)
                        CryptoManager.zeroize(keyCopy)
                    },
                    onError = { err ->
                        setAwaitingExternalResult(false)
                        CryptoManager.zeroize(keyCopy)
                        _snackbarMessage.value = err
                    }
                )
            }
            BiometricStatus.NONE_ENROLLED -> {
                viewModelScope.launch {
                    try {
                        val bound = repository.saveBiometricBinding(session.vaultId, keyCopy)
                        if (bound) {
                            repository.setBiometricAllowed(session.vaultId, true)
                            val latest = _activeSession.value ?: session
                            if (latest.vaultId == session.vaultId) {
                                _activeSession.value = latest.copy(isBiometricAllowed = true)
                            }
                            _snackbarMessage.value = "Biometric direct link enabled. Enroll a fingerprint or screen lock in Android Settings to unlock with biometrics."
                        } else {
                            _snackbarMessage.value = "Could not save biometric link. Please try again."
                        }
                    } catch (e: Throwable) {
                        android.util.Log.e("MainViewModel", "Biometric enroll-pending bind error", e)
                        _snackbarMessage.value = "Could not update biometric setting."
                    } finally {
                        CryptoManager.zeroize(keyCopy)
                    }
                }
            }
            BiometricStatus.UNAVAILABLE -> {
                CryptoManager.zeroize(keyCopy)
                _snackbarMessage.value = "No biometric sensor or screen lock is available on this device."
            }
        }
    }

    fun deleteCurrentVault() {
        val session = _activeSession.value ?: return
        viewModelScope.launch {
            try {
                repository.deleteCurrentVault(session)
                lockActiveVault()
                _showSettingsDialog.value = false
                val hasRemaining = repository.hasAnyVaults()
                _isFirstLaunchSetup.value = !hasRemaining
                _setupStep.value = SetupStep.SET_PIN
                _snackbarMessage.value = "Vault destroyed and shredded successfully."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Delete vault error", e)
                _snackbarMessage.value = "Error destroying vault: ${e.localizedMessage}"
            }
        }
    }

    private fun cleanupTempPreviewFile() {
        _tempPreviewFile.value?.let { file ->
            if (file.exists()) file.delete()
        }
        _tempPreviewFile.value = null
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun showSnackbarMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun setShowWhitepaper(show: Boolean) {
        _showWhitepaper.value = show
    }

    fun setShowNoteDialog(show: Boolean) { _showNoteDialog.value = show }
    fun setShowVoiceDialog(show: Boolean) { _showVoiceDialog.value = show }
    fun setShowCreateVaultDialog(show: Boolean) { _showCreateVaultDialog.value = show }
    fun setShowSettingsDialog(show: Boolean) { _showSettingsDialog.value = show }

    // Screen Navigation
    fun openSettingsScreen() { _showSettingsScreen.value = true }
    fun closeSettingsScreen() { _showSettingsScreen.value = false }

    fun openTrashScreen() {
        _showTrashScreen.value = true
        loadTrashedItems()
    }
    fun closeTrashScreen() { _showTrashScreen.value = false }

    fun openIntruderLogsDialog() {
        _showIntruderLogsDialog.value = true
        _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
    }
    fun closeIntruderLogsDialog() { _showIntruderLogsDialog.value = false }

    fun openResetCredentialsDialog() { _showResetCredentialsDialog.value = true }
    fun closeResetCredentialsDialog() { _showResetCredentialsDialog.value = false }

    // Settings Configuration
    fun setVaultTimeoutSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(MIN_VAULT_TIMEOUT_SECONDS, MAX_VAULT_TIMEOUT_SECONDS)
        _vaultTimeoutSeconds.value = clamped
        recordUserInteraction()
        getApplication<Application>()
            .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
            .edit()
            .putInt("vault_timeout_seconds", clamped)
            .apply()
    }

    fun setScreenProtectionEnabled(enabled: Boolean) {
        _isScreenProtectionEnabled.value = enabled
        ScreenProtectionManager.setEnabled(getApplication(), enabled)
        _snackbarMessage.value = if (enabled) {
            "Screen Protection enabled: screenshots, recordings, and virtual displays are blocked."
        } else {
            "Screen Protection disabled: screenshots and screen capture are now allowed."
        }
    }

    fun setAppearanceMode(mode: AppAppearanceMode) {
        _appearanceMode.value = mode
        getApplication<Application>()
            .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
            .edit()
            .putString("app_appearance_mode", mode.name)
            .apply()
    }

    // Intruder Alert & Logs
    fun dismissIntruderAlert() {
        _unreviewedIntruderCapture.value?.let { capture ->
            IntruderManager.markReviewed(getApplication(), capture.id)
        }
        _unreviewedIntruderCapture.value = null
        _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
    }

    fun setIntruderSelfieEnabled(enabled: Boolean) {
        _isIntruderSelfieEnabled.value = enabled
        IntruderManager.setEnabled(getApplication(), enabled)
    }

    fun deleteIntruderCapture(id: String) {
        IntruderManager.deleteCapture(getApplication(), id)
        _intruderCapturesList.value = IntruderManager.getAllCaptures(getApplication())
    }

    fun clearAllIntruderLogs() {
        IntruderManager.clearAll(getApplication())
        _intruderCapturesList.value = emptyList()
    }

    // Trash Folder Management
    fun setTrashRetentionDays(days: Int) {
        val clamped = days.coerceIn(1, 90)
        _trashRetentionDays.value = clamped
        getApplication<Application>()
            .getSharedPreferences("cipher_vault_prefs", Application.MODE_PRIVATE)
            .edit()
            .putInt("trash_retention_days", clamped)
            .apply()
        viewModelScope.launch {
            repository.purgeExpiredTrash(clamped)
            loadTrashedItems()
        }
    }

    fun loadTrashedItems() {
        val session = _activeSession.value ?: run {
            _trashedItems.value = emptyList()
            _trashedCount.value = 0
            return
        }
        viewModelScope.launch {
            try {
                val entities = repository.getTrashedItemsForVaultFlow(session.vaultId).firstOrNull() ?: emptyList()
                val decrypted = withContext(Dispatchers.IO) {
                    entities
                        .filter { it.vaultId == session.vaultId }
                        .map { entity -> repository.decryptItem(session, entity) }
                }
                if (_activeSession.value?.vaultId != session.vaultId) return@launch
                _trashedItems.value = decrypted
                _trashedCount.value = decrypted.size
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error loading trashed items: ${e.message}")
            }
        }
    }

    fun moveItemToTrash(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        if (item.entity.vaultId != session.vaultId) return
        viewModelScope.launch {
            try {
                if (_selectedItemForViewer.value?.entity?.id == item.entity.id) {
                    closeItemViewer()
                }
                if (_selectedItemForDetail.value?.entity?.id == item.entity.id) {
                    dismissItemDetails()
                }
                _selectedItemForMenu.value = null
                runTrackedDeletion(
                    vaultId = session.vaultId,
                    items = listOf(item),
                    isPermanentShred = false
                ) { target ->
                    repository.moveItemToTrash(target.entity)
                }
                _vaultItems.value = _vaultItems.value.filter { it.entity.id != item.entity.id }
                loadTrashedItems()
                _snackbarMessage.value = "Moved '${item.plainName}' to Trash (retained for ${_trashRetentionDays.value} days)."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error moving item to trash: ${e.message}", e)
                _snackbarMessage.value = "Error moving to trash: ${e.localizedMessage}"
            }
        }
    }

    fun batchMoveToTrash(items: List<DecryptedVaultItem>) {
        val session = _activeSession.value ?: return
        val scopedItems = items.filter { it.entity.vaultId == session.vaultId }
        if (scopedItems.isEmpty()) return
        val targetIds = scopedItems.map { it.entity.id }.toSet()
        viewModelScope.launch {
            try {
                if (_selectedItemForViewer.value?.let { it.entity.id in targetIds } == true) {
                    closeItemViewer()
                }
                if (_selectedItemForDetail.value?.let { it.entity.id in targetIds } == true) {
                    dismissItemDetails()
                }
                _selectedItemForMenu.value = null
                runTrackedDeletion(
                    vaultId = session.vaultId,
                    items = scopedItems,
                    isPermanentShred = false
                ) { target ->
                    repository.moveItemToTrash(target.entity)
                }
                _vaultItems.value = _vaultItems.value.filter { it.entity.id !in targetIds }
                loadTrashedItems()
                _snackbarMessage.value = "Moved ${scopedItems.size} item(s) to Trash (retained for ${_trashRetentionDays.value} days)."
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Error in batchMoveToTrash: ${e.message}", e)
                _snackbarMessage.value = "Error moving to trash: ${e.localizedMessage}"
            }
        }
    }

    fun restoreItemFromTrash(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        if (item.entity.vaultId != session.vaultId) return
        viewModelScope.launch {
            repository.restoreItemFromTrash(item.entity)
            loadTrashedItems()
            _snackbarMessage.value = "Restored '${item.plainName}' to vault."
        }
    }

    fun permanentlyDeleteItemFromTrash(item: DecryptedVaultItem) {
        val session = _activeSession.value ?: return
        if (item.entity.vaultId != session.vaultId) return
        viewModelScope.launch {
            runTrackedDeletion(
                vaultId = session.vaultId,
                items = listOf(item),
                isPermanentShred = true
            ) { target ->
                repository.shredAndDeleteItem(target.entity)
            }
            loadTrashedItems()
            _snackbarMessage.value = "Permanently shredded '${item.plainName}'."
        }
    }

    fun restoreMultipleItemsFromTrash(items: List<DecryptedVaultItem>) {
        val session = _activeSession.value ?: return
        val scopedItems = items.filter { it.entity.vaultId == session.vaultId }
        if (scopedItems.isEmpty()) return
        viewModelScope.launch {
            for (item in scopedItems) {
                repository.restoreItemFromTrash(item.entity)
            }
            loadTrashedItems()
            _snackbarMessage.value = "Restored ${scopedItems.size} item(s) to vault."
        }
    }

    fun permanentlyDeleteMultipleItemsFromTrash(items: List<DecryptedVaultItem>) {
        val session = _activeSession.value ?: return
        val scopedItems = items.filter { it.entity.vaultId == session.vaultId }
        if (scopedItems.isEmpty()) return
        viewModelScope.launch {
            runTrackedDeletion(
                vaultId = session.vaultId,
                items = scopedItems,
                isPermanentShred = true
            ) { target ->
                repository.shredAndDeleteItem(target.entity)
            }
            loadTrashedItems()
            _snackbarMessage.value = "Permanently shredded ${scopedItems.size} item(s)."
        }
    }

    // Import Deletion Confirmation
    fun onFilesSelectedForImport(uris: List<Uri>, defaultType: VaultItemType) {
        if (uris.isEmpty()) return
        if (_activeSession.value == null) return
        recordUserInteraction()
        _pendingImportUris.value = uris
        _pendingImportType.value = defaultType
        _showImportDeletePrompt.value = true
    }

    fun dismissImportDeletePrompt() {
        _showImportDeletePrompt.value = false
        _pendingImportUris.value = emptyList()
    }

    fun confirmImport(deleteOriginals: Boolean) {
        val uris = _pendingImportUris.value
        val type = _pendingImportType.value
        val session = _activeSession.value ?: return
        _showImportDeletePrompt.value = false
        _pendingImportUris.value = emptyList()

        if (uris.isEmpty()) return

        recordUserInteraction()
        VaultImportManager.enqueueImport(
            appContext = getApplication<Application>(),
            repository = repository,
            session = session,
            uris = uris,
            defaultType = type,
            deleteOriginals = deleteOriginals
        )
    }

    // Batch Export
    fun prepareBatchExport(items: List<DecryptedVaultItem>) {
        _batchExportItems.value = items
    }

    fun clearBatchExport() {
        _batchExportItems.value = emptyList()
    }

    fun executeBatchExportToInternalStorage(locationDir: String) {
        val items = _batchExportItems.value
        val session = _activeSession.value ?: return
        _batchExportItems.value = emptyList()
        viewModelScope.launch {
            var successCount = 0
            for (item in items) {
                val (ok, _) = repository.exportItemToInternalStorageLocation(session, item.entity, locationDir)
                if (ok) successCount++
            }
            _snackbarMessage.value = "Exported $successCount item(s) to $locationDir."
        }
    }

    fun executeBatchExportToFolder(treeUri: Uri) {
        val items = _batchExportItems.value
        val session = _activeSession.value ?: return
        _batchExportItems.value = emptyList()
        viewModelScope.launch {
            var successCount = 0
            for (item in items) {
                val ok = repository.exportItemToFolderTree(session, item.entity, treeUri)
                if (ok) successCount++
            }
            _snackbarMessage.value = "Exported $successCount item(s) to selected folder."
        }
    }

    fun executeBatchExportToPublicStorage() {
        val items = _batchExportItems.value
        val session = _activeSession.value ?: return
        _batchExportItems.value = emptyList()
        viewModelScope.launch {
            var successCount = 0
            for (item in items) {
                val (ok, _) = repository.exportItemToPublicStorage(session, item.entity)
                if (ok) successCount++
            }
            _snackbarMessage.value = "Exported $successCount item(s) to public media storage."
        }
    }

    // Reset Credentials Flow
    suspend fun verifyCurrentCredential(entered: String): Boolean {
        val session = _activeSession.value ?: return false
        return withContext(Dispatchers.IO) {
            try {
                val vault = database.vaultDao().getVaultById(session.vaultId) ?: return@withContext false
                val salt = android.util.Base64.decode(vault.saltBase64, android.util.Base64.NO_WRAP)
                val candidateKey = CryptoManager.deriveVaultMasterKey(entered.toCharArray(), salt)
                val isValid = CryptoManager.testVerifierBlock(
                    cipherBase64 = vault.verifierCipherBase64,
                    ivBase64 = vault.verifierIvBase64,
                    vaultId = vault.vaultId,
                    derivedKey = candidateKey
                )
                CryptoManager.zeroize(candidateKey)
                isValid
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Verify current credential error: ${e.message}")
                false
            }
        }
    }

    suspend fun submitNewCredentials(newCredential: String, newType: CredentialType): Boolean {
        val session = _activeSession.value ?: return false
        return withContext(Dispatchers.IO) {
            try {
                val updatedSession = repository.resetVaultCredentials(
                    session = session,
                    newCredential = newCredential.toCharArray(),
                    newCredentialType = newType
                )
                _activeSession.value = updatedSession
                _snackbarMessage.value = "Security credentials updated successfully."
                true
            } catch (e: Throwable) {
                android.util.Log.e("MainViewModel", "Submit new credentials error: ${e.message}", e)
                false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        lockActiveVault()
    }

    companion object {
        const val MIN_VAULT_TIMEOUT_SECONDS = 40
        const val MAX_VAULT_TIMEOUT_SECONDS = 120
        const val DEFAULT_VAULT_TIMEOUT_SECONDS = 40
    }
}
