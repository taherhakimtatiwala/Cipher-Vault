package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @org.junit.Before
  fun setUp() {
    com.example.crypto.CryptoManager.pepper = { input ->
      javax.crypto.Mac.getInstance("HmacSHA256").run {
        init(javax.crypto.spec.SecretKeySpec(ByteArray(32) { 1 }, "HmacSHA256"))
        doFinal(input)
      }
    }
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
      db.clearAllTables()
    }
    context.getSharedPreferences("cipher_vault_biometrics", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("CipherVault", appName)
  }

  @Test
  fun `encrypt and decrypt stream matches original bytes`() {
    val key = ByteArray(32) { it.toByte() }
    val originalData = ByteArray(65536) { (it % 256).toByte() }
    val encOut = java.io.ByteArrayOutputStream()
    com.example.crypto.CryptoManager.encryptStream(
      java.io.ByteArrayInputStream(originalData),
      encOut,
      key
    )
    val decOut = java.io.ByteArrayOutputStream()
    com.example.crypto.CryptoManager.decryptStream(
      java.io.ByteArrayInputStream(encOut.toByteArray()),
      decOut,
      key
    )
    org.junit.Assert.assertArrayEquals(originalData, decOut.toByteArray())
  }

  @Test
  fun `resolveExportDetails preserves and fixes image extensions and MIME types`() {
    val (name1, mime1) = com.example.crypto.CryptoManager.resolveExportDetails(
      originalName = "holiday_photo.bin",
      mimeType = "image/jpeg",
      itemType = com.example.data.VaultItemType.PHOTO
    )
    assertEquals("holiday_photo.jpg", name1)
    assertEquals("image/jpeg", mime1)

    val (name2, mime2) = com.example.crypto.CryptoManager.resolveExportDetails(
      originalName = "screenshot",
      mimeType = "image/png",
      itemType = com.example.data.VaultItemType.PHOTO
    )
    assertEquals("screenshot.png", name2)
    assertEquals("image/png", mime2)

    val (name3, mime3) = com.example.crypto.CryptoManager.resolveExportDetails(
      originalName = "document",
      mimeType = "application/pdf",
      itemType = com.example.data.VaultItemType.DOCUMENT
    )
    assertEquals("document.pdf", name3)
    assertEquals("application/pdf", mime3)
  }

  @Test
  fun `CredentialUtils encodes and decodes patterns correctly`() {
    val nodes = listOf(0, 1, 2, 5, 8)
    val encoded = com.example.crypto.CredentialUtils.patternToString(nodes)
    assertEquals("PATTERN:0-1-2-5-8", encoded)
    org.junit.Assert.assertTrue(com.example.crypto.CredentialUtils.isPattern(encoded))
    val decoded = com.example.crypto.CredentialUtils.stringToPattern(encoded)
    assertEquals(nodes, decoded)
  }

  @Test
  fun `deriveVaultMasterKey verifies PIN Password and Pattern securely`() {
    val salt = com.example.crypto.CryptoManager.generateRandomSalt()
    val pinKey = com.example.crypto.CryptoManager.deriveVaultMasterKey("1234".toCharArray(), salt)
    val passwordKey = com.example.crypto.CryptoManager.deriveVaultMasterKey("CustomerSecretP@ss!".toCharArray(), salt)
    val patternKey = com.example.crypto.CryptoManager.deriveVaultMasterKey("PATTERN:0-1-4-7-8".toCharArray(), salt)

    val verifierBlock = com.example.crypto.CryptoManager.createVerifierBlock("vault-1", patternKey)

    // Pattern matches
    org.junit.Assert.assertTrue(
      com.example.crypto.CryptoManager.testVerifierBlock(
        verifierBlock.cipherBase64,
        verifierBlock.ivBase64,
        "vault-1",
        patternKey
      )
    )

    // PIN does not match
    org.junit.Assert.assertFalse(
      com.example.crypto.CryptoManager.testVerifierBlock(
        verifierBlock.cipherBase64,
        verifierBlock.ivBase64,
        "vault-1",
        pinKey
      )
    )

    // Password does not match
    org.junit.Assert.assertFalse(
      com.example.crypto.CryptoManager.testVerifierBlock(
        verifierBlock.cipherBase64,
        verifierBlock.ivBase64,
        "vault-1",
        passwordKey
      )
    )
  }

  @Test
  fun `DisguiseSkin resolves ids and provides functional properties`() {
    assertEquals(com.example.disguise.DisguiseSkin.CALCULATOR, com.example.disguise.DisguiseSkin.fromId("calculator"))
    assertEquals(com.example.disguise.DisguiseSkin.NOTES, com.example.disguise.DisguiseSkin.fromId("notes"))
    assertEquals(com.example.disguise.DisguiseSkin.FLASHLIGHT, com.example.disguise.DisguiseSkin.fromId("flashlight"))
    assertEquals(com.example.disguise.DisguiseSkin.VAULT, com.example.disguise.DisguiseSkin.fromId("converter"))
    assertEquals(com.example.disguise.DisguiseSkin.VAULT, com.example.disguise.DisguiseSkin.fromId("weather"))
    assertEquals(com.example.disguise.DisguiseSkin.VAULT, com.example.disguise.DisguiseSkin.fromId("scanner"))
    assertEquals(com.example.disguise.DisguiseSkin.VAULT, com.example.disguise.DisguiseSkin.fromId("unknown_id"))

    assertEquals("Calculator", com.example.disguise.DisguiseSkin.CALCULATOR.appLabel)
    assertEquals("Notes", com.example.disguise.DisguiseSkin.NOTES.appLabel)
    assertEquals("Flashlight", com.example.disguise.DisguiseSkin.FLASHLIGHT.appLabel)
  }

  @Test
  fun `evaluateMathExpression calculates correct results with operator precedence`() {
    val res1 = com.example.disguise.evaluateMathExpression("2+3*4")
    assertEquals(14.0, res1, 0.0001)

    val res2 = com.example.disguise.evaluateMathExpression("(10-4)/2")
    assertEquals(3.0, res2, 0.0001)

    val res3 = com.example.disguise.evaluateMathExpression("2^3+1")
    assertEquals(9.0, res3, 0.0001)
  }

  @Test
  fun `DisguiseManager updates active skin and persists settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.disguise.DisguiseManager.setActiveSkin(context, com.example.disguise.DisguiseSkin.CALCULATOR, true)
    org.junit.Assert.assertTrue(com.example.disguise.DisguiseManager.isDisguiseEnabled(context))
    assertEquals(com.example.disguise.DisguiseSkin.CALCULATOR, com.example.disguise.DisguiseManager.getActiveSkin(context))

    com.example.disguise.DisguiseManager.setDisguiseEnabled(context, false)
    org.junit.Assert.assertFalse(com.example.disguise.DisguiseManager.isDisguiseEnabled(context))
  }

  @Test
  fun `DecoyNotesStorage starts empty without seed data and supports categories favourites lock duplicate and export`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    java.io.File(context.filesDir, "decoy_notes.json").delete()
    java.io.File(context.filesDir, "decoy_note_categories.json").delete()
    context.getSharedPreferences("decoy_notes_meta", Context.MODE_PRIVATE).edit().clear().commit()

    // 1. Fresh Notes disguise must start completely empty (zero seed data)
    val initialNotes = com.example.disguise.DecoyNotesStorage.loadNotes(context)
    org.junit.Assert.assertTrue(initialNotes.isEmpty())

    // 2. Legacy seed notes written from older versions are purged while preserving user notes
    val legacySeed = com.example.disguise.DecoyNote(
      title = "Weekly Groceries",
      content = "• Oat milk\n• Avocados & lemons",
      timestamp = "Yesterday"
    )
    val userNote = com.example.disguise.DecoyNote(
      title = "Project Kickoff",
      content = "Agenda and milestones",
      timestamp = "Today",
      category = "Work",
      isFavorite = true,
      isLocked = true,
      lockPinHash = com.example.disguise.DecoyNotesStorage.hashNotePin("4321")
    )
    com.example.disguise.DecoyNotesStorage.saveNotes(context, listOf(legacySeed, userNote))
    com.example.disguise.DecoyNotesStorage.purgeLegacySeedData(context)

    val reloaded = com.example.disguise.DecoyNotesStorage.loadNotes(context)
    assertEquals(1, reloaded.size)
    assertEquals("Project Kickoff", reloaded.first().title)
    assertEquals("Work", reloaded.first().category)
    org.junit.Assert.assertTrue(reloaded.first().isFavorite)
    org.junit.Assert.assertTrue(reloaded.first().isLocked)

    // 3. Note PIN lock verification
    org.junit.Assert.assertTrue(com.example.disguise.DecoyNotesStorage.verifyNotePin(reloaded.first(), "4321"))
    org.junit.Assert.assertFalse(com.example.disguise.DecoyNotesStorage.verifyNotePin(reloaded.first(), "9999"))

    // 4. Duplicate note & export helpers
    val copy = com.example.disguise.DecoyNotesStorage.duplicateNote(reloaded.first(), "Now")
    assertEquals("Project Kickoff (Copy)", copy.title)
    assertEquals("Work", copy.category)
    org.junit.Assert.assertNotEquals(reloaded.first().id, copy.id)
    assertEquals("Project_Kickoff.txt", com.example.disguise.DecoyNotesStorage.buildExportFileName(reloaded.first()))
    org.junit.Assert.assertTrue(com.example.disguise.DecoyNotesStorage.formatNoteForExport(reloaded.first()).contains("Agenda and milestones"))

    // 5. Custom categories persist
    com.example.disguise.DecoyNotesStorage.saveCategories(context, listOf("Travel", "Finance"))
    val cats = com.example.disguise.DecoyNotesStorage.loadCategories(context)
    org.junit.Assert.assertTrue("Travel" in cats)
    org.junit.Assert.assertTrue("Finance" in cats)
  }

  @Test
  fun `DisguiseManager applyLauncherAlias keeps MainActivity enabled`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager
    val mainComp = android.content.ComponentName(context.packageName, "com.example.MainActivity")

    // Applying disguise must NOT disable MainActivity
    com.example.disguise.DisguiseManager.applyLauncherAlias(context, com.example.disguise.DisguiseSkin.CALCULATOR, true)
    val state = pm.getComponentEnabledSetting(mainComp)
    org.junit.Assert.assertNotEquals(android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, state)

    // Reverting to vault must also keep MainActivity enabled
    com.example.disguise.DisguiseManager.applyLauncherAlias(context, com.example.disguise.DisguiseSkin.VAULT, false)
    val stateAfter = pm.getComponentEnabledSetting(mainComp)
    org.junit.Assert.assertNotEquals(android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, stateAfter)
  }

  @Test
  fun `Photo thumbnail generation handles missing or empty blobs gracefully without crashing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)
    val session = com.example.data.ActiveVaultSession(
      vaultId = "test-vault",
      name = "Test Vault",
      colorCode = 0xFF00E5FF,
      masterKey = ByteArray(32) { 1 },
      isDuressDecoy = false,
      isBiometricAllowed = false
    )
    val emptyItem = com.example.data.VaultItemEntity(
      id = "test-item-1",
      vaultId = "test-vault",
      itemType = com.example.data.VaultItemType.PHOTO,
      encryptedOriginalName = "enc",
      encryptedNameIv = "iv",
      encryptedMimeType = "enc",
      encryptedMimeIv = "iv",
      storageBlobFileName = "non_existent.blob",
      encryptedContent = null,
      contentIv = null,
      sizeBytes = 0
    )

    // Should return null safely without throwing any exception
    val thumb = repository.getThumbnailFile(session, emptyItem)
    org.junit.Assert.assertNull(thumb)

    val decrypted = repository.decryptItem(session, emptyItem)
    org.junit.Assert.assertNotNull(decrypted)
  }

  @Test
  fun `resolveExportDetails correctly handles audio files and extensions`() {
    val (name1, mime1) = com.example.crypto.CryptoManager.resolveExportDetails(
      originalName = "interview_audio",
      mimeType = "audio/mpeg",
      itemType = com.example.data.VaultItemType.AUDIO
    )
    assertEquals("interview_audio.mp3", name1)
    assertEquals("audio/mpeg", mime1)

    val (name2, mime2) = com.example.crypto.CryptoManager.resolveExportDetails(
      originalName = "voice_recording.bin",
      mimeType = "audio/wav",
      itemType = com.example.data.VaultItemType.AUDIO
    )
    assertEquals("voice_recording.wav", name2)
    assertEquals("audio/wav", mime2)
  }

  @Test
  fun `createVault creates Primary Vault with isDuressDecoy false and unlocks successfully`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    val primarySession = repository.createVault(
      name = "Primary Vault",
      pin = "1234".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false,
      isBiometricAllowed = true
    )

    assertEquals("Primary Vault", primarySession.name)
    org.junit.Assert.assertFalse(primarySession.isDuressDecoy)
    org.junit.Assert.assertTrue(primarySession.isBiometricAllowed)

    // Unlocking with primary PIN retrieves Primary Vault
    val unlocked = repository.unlockWithPin("1234".toCharArray())
    org.junit.Assert.assertNotNull(unlocked)
    assertEquals("Primary Vault", unlocked?.name)
    org.junit.Assert.assertFalse(unlocked!!.isDuressDecoy)
  }

  @Test
  fun `createVault creates Decoy Vault with isDuressDecoy true and populates starter decoy note`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    val decoySession = repository.createVault(
      name = "Decoy Vault",
      pin = "9999".toCharArray(),
      colorCode = 0xFFF43F5E,
      isDuressDecoy = true,
      isBiometricAllowed = false
    )

    assertEquals("Decoy Vault", decoySession.name)
    org.junit.Assert.assertTrue(decoySession.isDuressDecoy)

    // Verifies starter decoy note was created for believable duress defense
    val items = db.vaultItemDao().getItemsForVault(decoySession.vaultId)
    org.junit.Assert.assertTrue(items.isNotEmpty())
    val decryptedItem = repository.decryptItem(decoySession, items.first())
    org.junit.Assert.assertTrue(decryptedItem.plainName.contains("Notes"))
  }

  @Test
  fun `multi-PIN routing routes to correct vault without interference`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    // Primary Vault with PIN 5678
    repository.createVault(
      name = "My Real Secret Vault",
      pin = "5678".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false
    )

    // Decoy Vault with PIN 4321
    repository.createVault(
      name = "Safe Decoy Vault",
      pin = "4321".toCharArray(),
      colorCode = 0xFFF43F5E,
      isDuressDecoy = true
    )

    // Unlocking with 5678 routes exclusively to Primary Vault
    val primary = repository.unlockWithPin("5678".toCharArray())
    org.junit.Assert.assertNotNull(primary)
    assertEquals("My Real Secret Vault", primary?.name)
    org.junit.Assert.assertFalse(primary!!.isDuressDecoy)

    // Unlocking with 4321 routes exclusively to Decoy Vault
    val decoy = repository.unlockWithPin("4321".toCharArray())
    org.junit.Assert.assertNotNull(decoy)
    assertEquals("Safe Decoy Vault", decoy?.name)
    org.junit.Assert.assertTrue(decoy!!.isDuressDecoy)

    // Unlocking with invalid PIN returns null
    val invalid = repository.unlockWithPin("0000".toCharArray())
    org.junit.Assert.assertNull(invalid)
  }

  @Test(expected = IllegalArgumentException::class)
  fun `createVault rejects duplicate PIN to prevent multi-PIN collisions`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    repository.createVault(
      name = "Vault A",
      pin = "7777".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false
    )

    // Creating another vault with same PIN 7777 must throw IllegalArgumentException
    repository.createVault(
      name = "Vault B",
      pin = "7777".toCharArray(),
      colorCode = 0xFFF43F5E,
      isDuressDecoy = true
    )
  }

  @Test
  fun `create second decoy vault and import and view contents successfully`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    // Primary Vault
    repository.createVault(
      name = "Primary Vault",
      pin = "1111".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false
    )

    // Second Decoy Vault
    val decoySession = repository.createVault(
      name = "Second Decoy",
      pin = "2222".toCharArray(),
      colorCode = 0xFFF43F5E,
      isDuressDecoy = true
    )

    // Import a photo file
    val photoData = "Fake image content".toByteArray()
    val photoEntity = repository.importFileFromStream(
      session = decoySession,
      originalName = "my_photo.jpg",
      mimeType = "image/jpeg",
      itemType = com.example.data.VaultItemType.PHOTO,
      inputStream = java.io.ByteArrayInputStream(photoData),
      fileSize = photoData.size.toLong()
    )

    // Import a document file
    val docData = "Secret decoy notes and budget".toByteArray()
    val docEntity = repository.importFileFromStream(
      session = decoySession,
      originalName = "contract.pdf",
      mimeType = "application/pdf",
      itemType = com.example.data.VaultItemType.DOCUMENT,
      inputStream = java.io.ByteArrayInputStream(docData),
      fileSize = docData.size.toLong()
    )

    // Decrypt item metadata
    val decryptedPhoto = repository.decryptItem(decoySession, photoEntity)
    assertEquals("my_photo.jpg", decryptedPhoto.plainName)

    val decryptedDoc = repository.decryptItem(decoySession, docEntity)
    assertEquals("contract.pdf", decryptedDoc.plainName)

    // Decrypt blob to temp file (for viewing)
    val tempPhotoFile = java.io.File(context.cacheDir, "open_${photoEntity.id}.jpg")
    val photoSuccess = repository.decryptBlobToTempFile(decoySession, photoEntity, tempPhotoFile)
    org.junit.Assert.assertTrue(photoSuccess)
    org.junit.Assert.assertArrayEquals(photoData, tempPhotoFile.readBytes())

    val tempDocFile = java.io.File(context.cacheDir, "open_${docEntity.id}.pdf")
    val docSuccess = repository.decryptBlobToTempFile(decoySession, docEntity, tempDocFile)
    org.junit.Assert.assertTrue(docSuccess)
    org.junit.Assert.assertArrayEquals(docData, tempDocFile.readBytes())
  }

  @Test
  fun `calculator evaluates arithmetic and scientific math accurately`() {
    assertEquals(4.0, com.example.disguise.evaluateMathExpression("2+2"), 0.001)
    assertEquals(42.0, com.example.disguise.evaluateMathExpression("6*7"), 0.001)
    assertEquals(8.0, com.example.disguise.evaluateMathExpression("2^3"), 0.001)
    assertEquals(4.0, com.example.disguise.evaluateMathExpression("sqrt(16)"), 0.001)
    assertEquals(0.5, com.example.disguise.evaluateMathExpression("sin(30)"), 0.001)
    assertEquals(0.5, com.example.disguise.evaluateMathExpression("cos(60)"), 0.001)
    assertEquals(1.0, com.example.disguise.evaluateMathExpression("tan(45)"), 0.001)
  }

  @Test(expected = ArithmeticException::class)
  fun `calculator division by zero throws ArithmeticException`() {
    com.example.disguise.evaluateMathExpression("10/0")
  }

  @Test
  fun `creating second decoy vault allows importing and viewing contents under its isolated key`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    // Primary Vault
    repository.createVault(
      name = "Primary Vault",
      pin = "8881".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false
    )

    // 1st Decoy Vault
    repository.createVault(
      name = "First Decoy Vault",
      pin = "8882".toCharArray(),
      colorCode = 0xFFF43F5E,
      isDuressDecoy = true
    )

    // 2nd Decoy Vault
    val secondDecoy = repository.createVault(
      name = "Second Decoy Vault",
      pin = "8883".toCharArray(),
      colorCode = 0xFFA855F7,
      isDuressDecoy = true
    )

    org.junit.Assert.assertNotNull(secondDecoy)
    assertEquals("Second Decoy Vault", secondDecoy.name)
    org.junit.Assert.assertTrue(secondDecoy.isDuressDecoy)

    // Import confidential file into 2nd decoy vault
    val sampleFileBytes = "Second Decoy Sensitive Financial Records".toByteArray()
    val itemEntity = repository.importFileFromStream(
      session = secondDecoy,
      originalName = "tax_2025.pdf",
      mimeType = "application/pdf",
      itemType = com.example.data.VaultItemType.DOCUMENT,
      inputStream = java.io.ByteArrayInputStream(sampleFileBytes),
      fileSize = sampleFileBytes.size.toLong()
    )

    // Verify item entity exists in DB for this specific vault
    val vaultItems = db.vaultItemDao().getItemsForVault(secondDecoy.vaultId)
    org.junit.Assert.assertTrue(vaultItems.any { it.id == itemEntity.id })

    // Decrypt and view metadata
    val decryptedItem = repository.decryptItem(secondDecoy, itemEntity)
    assertEquals("tax_2025.pdf", decryptedItem.plainName)

    // Decrypt blob to temp preview file
    val previewFile = java.io.File(context.cacheDir, "open_${itemEntity.id}.pdf")
    val decryptedSuccessfully = repository.decryptBlobToTempFile(secondDecoy, itemEntity, previewFile)
    org.junit.Assert.assertTrue(decryptedSuccessfully)
    org.junit.Assert.assertTrue(previewFile.exists())
    org.junit.Assert.assertArrayEquals(sampleFileBytes, previewFile.readBytes())

    // Unlock via PIN routes to 2nd decoy session directly
    val unlockedSecondDecoy = repository.unlockWithPin("8883".toCharArray())
    org.junit.Assert.assertNotNull(unlockedSecondDecoy)
    assertEquals(secondDecoy.vaultId, unlockedSecondDecoy?.vaultId)
  }

  @Test
  fun `DisguiseManager enables specific alias when skin is changed`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager
    val calcComp = android.content.ComponentName(context.packageName, "com.example.AliasCalculator")
    val notesComp = android.content.ComponentName(context.packageName, "com.example.AliasNotes")
    val vaultComp = android.content.ComponentName(context.packageName, "com.example.AliasVault")

    // Activate Calculator disguise
    com.example.disguise.DisguiseManager.applyLauncherAlias(context, com.example.disguise.DisguiseSkin.CALCULATOR, true)
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      pm.getComponentEnabledSetting(calcComp)
    )
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      pm.getComponentEnabledSetting(vaultComp)
    )

    // Activate Notes disguise
    com.example.disguise.DisguiseManager.applyLauncherAlias(context, com.example.disguise.DisguiseSkin.NOTES, true)
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      pm.getComponentEnabledSetting(notesComp)
    )
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      pm.getComponentEnabledSetting(calcComp)
    )
  }

  @Test
  fun `moving item to trash and shredding deletes correctly from repository`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    val session = repository.createVault(
      name = "Unique Test Vault",
      pin = "7391".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false,
      isBiometricAllowed = true
    )
    val noteEntity = repository.saveSecureNote(session, "Secret Note 1", "Classified contents")
    val docEntity = repository.saveSecureNote(session, "Secret Note 2", "Top secret memo")

    var activeItems = repository.getItemsForVaultFlow(session.vaultId).first()
    assertEquals(2, activeItems.size)

    // Move first item to trash
    repository.moveItemToTrash(noteEntity)
    activeItems = repository.getItemsForVaultFlow(session.vaultId).first()
    assertEquals(1, activeItems.size)
    assertEquals(docEntity.id, activeItems.first().id)

    val trashed = repository.getAllTrashedItemsFlow().first()
    org.junit.Assert.assertTrue(trashed.any { it.id == noteEntity.id })

    // Shred second item permanently
    val shredResult = repository.shredAndDeleteItem(docEntity)
    org.junit.Assert.assertTrue(shredResult.success)
    activeItems = repository.getItemsForVaultFlow(session.vaultId).first()
    assertEquals(0, activeItems.size)
  }

  @Test
  fun `IntruderManager triggers capture on 3 consecutive failed attempts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.security.IntruderManager.setEnabled(context, true)
    com.example.security.IntruderManager.clearAll(context)
    com.example.security.IntruderManager.recordSuccessfulUnlock()

    val attempt1 = com.example.security.IntruderManager.recordFailedAttempt(context)
    org.junit.Assert.assertNull(attempt1)

    val attempt2 = com.example.security.IntruderManager.recordFailedAttempt(context)
    org.junit.Assert.assertNull(attempt2)

    val attempt3 = com.example.security.IntruderManager.recordFailedAttempt(context)
    org.junit.Assert.assertNotNull(attempt3)
    assertEquals(1, com.example.security.IntruderManager.getAllCaptures(context).size)
    assertEquals(1, com.example.security.IntruderManager.getUnreviewedCaptures(context).size)

    // Verify unreviewed capture has valid image file path and formatted date
    val capture = attempt3!!
    org.junit.Assert.assertTrue(java.io.File(capture.imagePath).exists())
    org.junit.Assert.assertTrue(capture.formattedDate.isNotBlank())

    // Acknowledge alert marks reviewed
    com.example.security.IntruderManager.markAllReviewed(context)
    assertEquals(0, com.example.security.IntruderManager.getUnreviewedCaptures(context).size)
  }

  @Test
  fun `Biometric Direct Link toggles cleanly and binds strictly to Default Vault`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    // 1. Create Default Vault
    val defaultSession = repository.createVault(
      name = "Primary Vault",
      pin = "4242".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false,
      isBiometricAllowed = true
    )
    org.junit.Assert.assertTrue(defaultSession.isDefaultVault)
    org.junit.Assert.assertTrue(defaultSession.isBiometricAllowed)
    org.junit.Assert.assertTrue(repository.hasValidBiometricBinding())

    // 2. ActiveVaultSession equals must detect isBiometricAllowed changes for StateFlow updates
    val disabledCopy = defaultSession.copy(isBiometricAllowed = false)
    org.junit.Assert.assertNotEquals(defaultSession, disabledCopy)

    // 3. Create a secondary Hidden Vault (isDuressDecoy = false) — must NOT become default or steal biometrics
    val hiddenSession = repository.createVault(
      name = "Hidden Vault",
      pin = "8383".toCharArray(),
      colorCode = 0xFFA855F7,
      isDuressDecoy = false,
      isBiometricAllowed = false
    )
    org.junit.Assert.assertFalse(hiddenSession.isDefaultVault)
    org.junit.Assert.assertFalse(hiddenSession.isBiometricAllowed)

    // 4. Direct biometric unlock strictly opens Default Vault
    val bioUnlocked = repository.unlockBiometricDefaultVaultDirectly()
    org.junit.Assert.assertNotNull(bioUnlocked)
    assertEquals(defaultSession.vaultId, bioUnlocked!!.vaultId)
    org.junit.Assert.assertTrue(bioUnlocked.isDefaultVault)
    org.junit.Assert.assertTrue(bioUnlocked.isBiometricAllowed)

    // 5. Disable biometric direct link and verify unlock is blocked
    repository.setBiometricAllowed(defaultSession.vaultId, false)
    repository.clearBiometricBinding()
    org.junit.Assert.assertFalse(repository.hasValidBiometricBinding())
    org.junit.Assert.assertNull(repository.unlockBiometricDefaultVaultDirectly())

    // 6. Re-enable biometric direct link and verify unlock succeeds again
    val bound = repository.saveBiometricBinding(defaultSession.vaultId, defaultSession.masterKey)
    org.junit.Assert.assertTrue(bound)
    repository.setBiometricAllowed(defaultSession.vaultId, true)
    org.junit.Assert.assertTrue(repository.hasValidBiometricBinding())
    val reUnlocked = repository.unlockBiometricDefaultVaultDirectly()
    org.junit.Assert.assertNotNull(reUnlocked)
    assertEquals(defaultSession.vaultId, reUnlocked!!.vaultId)
  }

  @Test
  fun `PanicGestureDetector detects firm double shake and ignores single bump`() {
    val detector = com.example.security.PanicGestureDetector(
      shakeEnabled = true,
      flipEnabled = false,
      sensitivity = com.example.security.PanicSensitivity.MEDIUM
    )

    // Steady upright gravity: no trigger
    org.junit.Assert.assertNull(detector.processSample(0f, 0f, 9.81f, 1000L))

    // Single brief bump above threshold (~2.7g): should NOT trigger alone
    org.junit.Assert.assertNull(detector.processSample(26f, 0f, 9.81f, 1100L))

    // Too soon (<90ms peak debounce): still ignored
    org.junit.Assert.assertNull(detector.processSample(-26f, 0f, 9.81f, 1150L))

    // Second firm peak within 650ms window: triggers SHAKE
    val trigger = detector.processSample(-26f, 0f, 9.81f, 1260L)
    assertEquals(com.example.security.PanicTriggerType.SHAKE, trigger)

    // Cooldown (1500ms) suppresses immediate repeat triggers
    org.junit.Assert.assertNull(detector.processSample(28f, 0f, 9.81f, 1500L))
    org.junit.Assert.assertNull(detector.processSample(-28f, 0f, 9.81f, 1700L))

    // After cooldown expires, new double shake triggers again
    org.junit.Assert.assertNull(detector.processSample(28f, 0f, 9.81f, 3000L))
    val secondTrigger = detector.processSample(-28f, 0f, 9.81f, 3200L)
    assertEquals(com.example.security.PanicTriggerType.SHAKE, secondTrigger)
  }

  @Test
  fun `PanicGestureDetector detects upright to face-down flip after hold and avoids false start`() {
    val detector = com.example.security.PanicGestureDetector(
      shakeEnabled = false,
      flipEnabled = true,
      sensitivity = com.example.security.PanicSensitivity.MEDIUM
    )

    // Starting already face-down without upright baseline must NOT trigger
    org.junit.Assert.assertNull(detector.processSample(0f, 0f, -9.6f, 1000L))
    org.junit.Assert.assertNull(detector.processSample(0f, 0f, -9.6f, 1500L))

    // Establish upright/face-up baseline
    org.junit.Assert.assertNull(detector.processSample(0f, 2f, 9.5f, 2000L))

    // Flip face-down (first sample starts hold timer)
    org.junit.Assert.assertNull(detector.processSample(0.5f, 0.5f, -9.4f, 2300L))

    // Brief 100ms hold (<160ms): not yet triggered
    org.junit.Assert.assertNull(detector.processSample(0.4f, 0.4f, -9.5f, 2400L))

    // Held >= 160ms face-down: triggers FACE_DOWN_FLIP
    val trigger = detector.processSample(0.3f, 0.2f, -9.6f, 2500L)
    assertEquals(com.example.security.PanicTriggerType.FACE_DOWN_FLIP, trigger)
  }

  @Test
  fun `PanicGestureManager persists preferences and rejects VAULT as target skin`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.security.PanicGestureManager.setShakeEnabled(context, false)
    com.example.security.PanicGestureManager.setFlipEnabled(context, true)
    com.example.security.PanicGestureManager.setSensitivity(context, com.example.security.PanicSensitivity.HIGH)
    com.example.security.PanicGestureManager.setTargetSkin(context, com.example.disguise.DisguiseSkin.NOTES)

    org.junit.Assert.assertFalse(com.example.security.PanicGestureManager.isShakeEnabled(context))
    org.junit.Assert.assertTrue(com.example.security.PanicGestureManager.isFlipEnabled(context))
    assertEquals(com.example.security.PanicSensitivity.HIGH, com.example.security.PanicGestureManager.getSensitivity(context))
    assertEquals(com.example.disguise.DisguiseSkin.NOTES, com.example.security.PanicGestureManager.getTargetSkin(context))

    // Attempting to set VAULT as instant-hide target falls back to CALCULATOR
    com.example.security.PanicGestureManager.setTargetSkin(context, com.example.disguise.DisguiseSkin.VAULT)
    assertEquals(com.example.disguise.DisguiseSkin.CALCULATOR, com.example.security.PanicGestureManager.getTargetSkin(context))
  }

  @Test
  fun `ScreenProtectionManager persists preference and toggles FLAG_SECURE on Activity window`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("cipher_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    // Opt-in by default so initial launch does not blank streaming/virtual displays
    org.junit.Assert.assertFalse(com.example.security.ScreenProtectionManager.isEnabled(context))

    val controller = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).create()
    val activity = controller.get()

    // Enabling persists preference and sets FLAG_SECURE (blocks screenshots, recordings, and blanks virtual displays)
    com.example.security.ScreenProtectionManager.setEnabled(context, true)
    org.junit.Assert.assertTrue(com.example.security.ScreenProtectionManager.isEnabled(context))
    com.example.security.ScreenProtectionManager.applyToActivity(activity, true)
    val flagsWhenEnabled = activity.window.attributes.flags
    org.junit.Assert.assertTrue((flagsWhenEnabled and android.view.WindowManager.LayoutParams.FLAG_SECURE) != 0)

    // Disabling clears FLAG_SECURE and persists preference
    com.example.security.ScreenProtectionManager.setEnabled(context, false)
    org.junit.Assert.assertFalse(com.example.security.ScreenProtectionManager.isEnabled(context))
    com.example.security.ScreenProtectionManager.applyToActivity(activity, false)
    val flagsWhenDisabled = activity.window.attributes.flags
    org.junit.Assert.assertEquals(0, flagsWhenDisabled and android.view.WindowManager.LayoutParams.FLAG_SECURE)
  }

  @Test
  fun `Vault timeout defaults to 40 seconds and clamps cleanly between 40 and 120 seconds`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    app.getSharedPreferences("cipher_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    assertEquals(40, com.example.ui.MainViewModel.DEFAULT_VAULT_TIMEOUT_SECONDS)
    assertEquals(40, com.example.ui.MainViewModel.MIN_VAULT_TIMEOUT_SECONDS)
    assertEquals(120, com.example.ui.MainViewModel.MAX_VAULT_TIMEOUT_SECONDS)

    val viewModel = com.example.ui.MainViewModel(app)
    assertEquals(40, viewModel.vaultTimeoutSeconds.value)

    viewModel.setVaultTimeoutSeconds(15)
    assertEquals(40, viewModel.vaultTimeoutSeconds.value)

    viewModel.setVaultTimeoutSeconds(85)
    assertEquals(85, viewModel.vaultTimeoutSeconds.value)

    viewModel.setVaultTimeoutSeconds(240)
    assertEquals(120, viewModel.vaultTimeoutSeconds.value)
  }

  @Test
  fun `renameItem re-encrypts name and preserves file extension when omitted`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repo = com.example.data.VaultRepository(context, db)

    kotlinx.coroutines.runBlocking {
      val session = repo.createVault(
        name = "Primary Vault",
        pin = "4321".toCharArray(),
        colorCode = 0xFF00E5FF
      )
      val photo = repo.importFileFromStream(
        session = session,
        originalName = "IMG_2026.jpg",
        mimeType = "image/jpeg",
        itemType = com.example.data.VaultItemType.PHOTO,
        inputStream = java.io.ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)),
        fileSize = 4L
      )

      // Rename without typing extension -> preserves .jpg
      val (renamed1, finalName1) = repo.renameItem(session, photo, "Summer Vacation")
      assertEquals("Summer Vacation.jpg", finalName1)
      assertEquals("Summer Vacation.jpg", repo.decryptItem(session, renamed1).plainName)

      // Rename with explicit extension -> keeps explicit extension
      val (renamed2, finalName2) = repo.renameItem(session, renamed1, "Holiday.png")
      assertEquals("Holiday.png", finalName2)
      assertEquals("Holiday.png", repo.decryptItem(session, renamed2).plainName)

      // Rename note -> no extension appended
      val note = repo.saveSecureNote(session, "Old Title", "Secret body")
      val (renamedNote, finalNoteName) = repo.renameItem(session, note, "Updated Title")
      assertEquals("Updated Title", finalNoteName)
      assertEquals("Updated Title", repo.decryptItem(session, renamedNote).plainName)
    }
  }

  @Test
  fun `ImageOrientationUtils computes transforms for all non-normal EXIF orientations`() {
    org.junit.Assert.assertNull(
      com.example.util.ImageOrientationUtils.matrixForExifOrientation(android.media.ExifInterface.ORIENTATION_NORMAL)
    )
    org.junit.Assert.assertNull(
      com.example.util.ImageOrientationUtils.matrixForExifOrientation(android.media.ExifInterface.ORIENTATION_UNDEFINED)
    )
    val nonNormal = listOf(
      android.media.ExifInterface.ORIENTATION_ROTATE_90,
      android.media.ExifInterface.ORIENTATION_ROTATE_180,
      android.media.ExifInterface.ORIENTATION_ROTATE_270,
      android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
      android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL,
      android.media.ExifInterface.ORIENTATION_TRANSPOSE,
      android.media.ExifInterface.ORIENTATION_TRANSVERSE
    )
    for (tag in nonNormal) {
      org.junit.Assert.assertNotNull(
        "Expected non-null matrix for EXIF orientation $tag",
        com.example.util.ImageOrientationUtils.matrixForExifOrientation(tag)
      )
    }
  }

  @Test
  fun `trashed items and counts are strictly isolated between Default Vault and Hidden Vault`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.AppDatabase.getInstance(context)
    val repository = com.example.data.VaultRepository(context, db)

    val defaultSession = repository.createVault(
      name = "Default Vault",
      pin = "1122".toCharArray(),
      colorCode = 0xFF00E5FF,
      isDuressDecoy = false,
      isBiometricAllowed = true
    )
    val hiddenSession = repository.createVault(
      name = "Hidden Vault",
      pin = "8899".toCharArray(),
      colorCode = 0xFFA855F7,
      isDuressDecoy = false,
      isBiometricAllowed = false
    )

    val defaultNote = repository.saveSecureNote(defaultSession, "Default Secret", "Belongs only to default vault")
    val hiddenNote = repository.saveSecureNote(hiddenSession, "Hidden Secret", "Belongs only to hidden vault")

    // Move Default Vault item to Trash
    repository.moveItemToTrash(defaultNote)

    // Default Vault sees 1 trashed item; Hidden Vault must see 0 trashed items
    val defaultTrash = repository.getTrashedItemsForVaultFlow(defaultSession.vaultId).first()
    val hiddenTrash = repository.getTrashedItemsForVaultFlow(hiddenSession.vaultId).first()
    assertEquals(1, defaultTrash.size)
    assertEquals(defaultNote.id, defaultTrash.first().id)
    assertEquals(1, repository.getTrashedCountForVaultFlow(defaultSession.vaultId).first())

    assertEquals(0, hiddenTrash.size)
    assertEquals(0, repository.getTrashedCountForVaultFlow(hiddenSession.vaultId).first())

    // Move Hidden Vault item to Trash too — each vault sees only its own deleted item
    repository.moveItemToTrash(hiddenNote)
    val defaultTrashAfter = repository.getTrashedItemsForVaultFlow(defaultSession.vaultId).first()
    val hiddenTrashAfter = repository.getTrashedItemsForVaultFlow(hiddenSession.vaultId).first()
    assertEquals(listOf(defaultNote.id), defaultTrashAfter.map { it.id })
    assertEquals(listOf(hiddenNote.id), hiddenTrashAfter.map { it.id })
  }

  @Test
  fun `Recents disguise cover activates on pause and resolves non-vault disguised skin`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    app.getSharedPreferences("cipher_vault_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    app.getSharedPreferences("disguise_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val viewModel = com.example.ui.MainViewModel(app)

    // Default fallback when active skin is VAULT must never expose VAULT — uses panicTargetSkin (CALCULATOR)
    assertEquals(com.example.disguise.DisguiseSkin.CALCULATOR, viewModel.resolveRecentsDisguiseSkin())

    // Selecting Notes disguise updates the Recents disguise skin to NOTES
    viewModel.setDisguiseSkin(com.example.disguise.DisguiseSkin.NOTES, enabled = true)
    assertEquals(com.example.disguise.DisguiseSkin.NOTES, viewModel.resolveRecentsDisguiseSkin())

    // Disabling disguise mode falls back to non-VAULT panic target skin (NOTES)
    viewModel.setDisguiseSkin(com.example.disguise.DisguiseSkin.VAULT, enabled = false)
    org.junit.Assert.assertNotEquals(com.example.disguise.DisguiseSkin.VAULT, viewModel.resolveRecentsDisguiseSkin())

    // Activating Recents cover turns flag on; resuming clears it
    org.junit.Assert.assertFalse(viewModel.isRecentsDisguiseCoverVisible.value)
    viewModel.activateRecentsDisguiseCover()
    org.junit.Assert.assertTrue(viewModel.isRecentsDisguiseCoverVisible.value)
    viewModel.onActivityResumed()
    org.junit.Assert.assertFalse(viewModel.isRecentsDisguiseCoverVisible.value)
  }

  @Test
  fun `importing files into Hidden Vault succeeds across external picker lifecycle and stays isolated`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val db = com.example.data.AppDatabase.getInstance(app)
    val repo = com.example.data.VaultRepository(app, db)

    kotlinx.coroutines.runBlocking {
      val defaultSession = repo.createVault(
        name = "Primary Vault",
        pin = "1111".toCharArray(),
        colorCode = 0xFF00E5FF,
        isDuressDecoy = false,
        isBiometricAllowed = true
      )
      val hiddenSession = repo.createVault(
        name = "Secret Hidden Vault",
        pin = "7788".toCharArray(),
        colorCode = 0xFFA855F7,
        isDuressDecoy = false,
        isBiometricAllowed = false
      )

      val viewModel = com.example.ui.MainViewModel(app)
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      // Switch into the Hidden Vault
      viewModel.switchVault("7788")
      var waitMs = 0L
      while (viewModel.activeSession.value?.vaultId != hiddenSession.vaultId && waitMs < 4000L) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        kotlinx.coroutines.delay(50)
        waitMs += 50
      }
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      assertEquals(hiddenSession.vaultId, viewModel.activeSession.value?.vaultId)

      // Create a real local file URI to import
      val sampleFile = java.io.File(app.cacheDir, "hidden_import_test.txt")
      val sampleBytes = "Confidential Hidden Vault Document Payload".toByteArray()
      sampleFile.writeBytes(sampleBytes)
      val sampleUri = android.net.Uri.fromFile(sampleFile)

      // Simulate system file picker lifecycle: awaiting result -> onStop -> result callback -> onResume
      viewModel.setAwaitingExternalResult(true)
      viewModel.onActivityStopped()
      // Hidden vault must stay unlocked while external picker is open
      assertEquals(hiddenSession.vaultId, viewModel.activeSession.value?.vaultId)

      viewModel.setAwaitingExternalResult(false)
      viewModel.onFilesSelectedForImport(listOf(sampleUri), com.example.data.VaultItemType.DOCUMENT)
      viewModel.onActivityResumed()

      org.junit.Assert.assertTrue(viewModel.showImportDeletePrompt.value)
      assertEquals(listOf(sampleUri), viewModel.pendingImportUris.value)

      // Confirm import and wait for background VaultImportManager to finish
      viewModel.confirmImport(deleteOriginals = false)
      var importWait = 0L
      while (importWait < 4000L) {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val hiddenItemsNow = db.vaultItemDao().getItemsForVault(hiddenSession.vaultId)
        if (hiddenItemsNow.isNotEmpty() && !com.example.data.VaultImportManager.isTransferActive()) {
          break
        }
        kotlinx.coroutines.delay(50)
        importWait += 50
      }

      val hiddenItems = db.vaultItemDao().getItemsForVault(hiddenSession.vaultId)
      val defaultItems = db.vaultItemDao().getItemsForVault(defaultSession.vaultId)
      assertEquals(1, hiddenItems.size)
      assertEquals(0, defaultItems.size)

      val decrypted = repo.decryptItem(hiddenSession, hiddenItems.first())
      val outFile = java.io.File(app.cacheDir, "hidden_import_verify.txt")
      val ok = repo.decryptBlobToTempFile(hiddenSession, decrypted.entity, outFile)
      org.junit.Assert.assertTrue(ok)
      org.junit.Assert.assertArrayEquals(sampleBytes, outFile.readBytes())

      sampleFile.delete()
      outFile.delete()
      viewModel.lockActiveVault()
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `DecoyNotesStorage formats multiple notes and deduplicates bulk export filenames`() {
    val note1 = com.example.disguise.DecoyNote(
      title = "Meeting Notes",
      content = "Discuss Q4 roadmap",
      timestamp = "Dec 13, 10:00",
      category = "Work"
    )
    val note2 = com.example.disguise.DecoyNote(
      title = "Meeting Notes",
      content = "Follow-up action items",
      timestamp = "Dec 13, 11:30",
      category = "Work"
    )
    val note3 = com.example.disguise.DecoyNote(
      title = "Shopping",
      content = "Coffee beans",
      timestamp = "Dec 13, 12:00",
      category = "Personal"
    )

    val combined = com.example.disguise.DecoyNotesStorage.formatMultipleNotesForExport(listOf(note1, note3))
    org.junit.Assert.assertTrue(combined.contains("Notes Export (2 notes)"))
    org.junit.Assert.assertTrue(combined.contains("Discuss Q4 roadmap"))
    org.junit.Assert.assertTrue(combined.contains("Coffee beans"))

    assertEquals(
      "Notes_Export_3_notes.txt",
      com.example.disguise.DecoyNotesStorage.buildBulkExportFileName(listOf(note1, note2, note3))
    )

    val entries = com.example.disguise.DecoyNotesStorage.buildUniqueExportEntries(listOf(note1, note2, note3))
    assertEquals(listOf("Meeting_Notes.txt", "Meeting_Notes_2.txt", "Shopping.txt"), entries.map { it.first })
  }

  @Test
  fun `DisguiseManager syncLauncherAliasIfNeeded activates disguise alias after instant panic hide`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pm = context.packageManager

    // Simulate panic instant-hide switching UI to NOTES without immediate PackageManager toggle
    com.example.disguise.DisguiseManager.enableInstantDisguiseUi(context, com.example.disguise.DisguiseSkin.NOTES)
    org.junit.Assert.assertTrue(com.example.disguise.DisguiseManager.isDisguiseEnabled(context))
    assertEquals(com.example.disguise.DisguiseSkin.NOTES, com.example.disguise.DisguiseManager.getActiveSkin(context))

    // Syncing launcher alias on backgrounding enables AliasNotes and disables AliasVault
    com.example.disguise.DisguiseManager.syncLauncherAliasIfNeeded(context)
    val notesComp = android.content.ComponentName(context.packageName, "com.example.AliasNotes")
    val vaultComp = android.content.ComponentName(context.packageName, "com.example.AliasVault")
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      pm.getComponentEnabledSetting(notesComp)
    )
    assertEquals(
      android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
      pm.getComponentEnabledSetting(vaultComp)
    )
  }
}





