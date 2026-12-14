package com.example.disguise

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class DecoyNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val timestamp: String,
    val colorHex: Long = 0xFFF59E0B,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isLocked: Boolean = false,
    val lockPinHash: String = "",
    val category: String = DecoyNotesStorage.DEFAULT_CATEGORY
)

object DecoyNotesStorage {
    private const val FILE_NAME = "decoy_notes.json"
    private const val CATEGORIES_FILE_NAME = "decoy_note_categories.json"
    private const val PREFS_NAME = "decoy_notes_meta"
    private const val KEY_SEED_PURGED = "legacy_seed_purged_v1"

    const val DEFAULT_CATEGORY = "General"

    val BUILTIN_CATEGORIES = listOf(
        DEFAULT_CATEGORY,
        "Personal",
        "Work",
        "Ideas",
        "Tasks"
    )

    // Exact signatures of previously bundled seed notes so applying Notes disguise cleans them out
    // without ever touching notes created by the user.
    private val LEGACY_SEED_SIGNATURES = listOf(
        "Weekly Groceries" to "Oat milk",
        "Book Wishlist" to "Project Hail Mary",
        "Apartment Maintenance" to "AC filter check"
    )

    fun isLegacySeedNote(note: DecoyNote): Boolean {
        return LEGACY_SEED_SIGNATURES.any { (seedTitle, contentSnippet) ->
            note.title == seedTitle && note.content.contains(contentSnippet)
        }
    }

    /**
     * Removes any previously auto-generated seed notes from storage while keeping all user-created notes.
     */
    fun purgeLegacySeedData(context: Context) {
        val file = File(context.filesDir, FILE_NAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!file.exists()) {
            prefs.edit().putBoolean(KEY_SEED_PURGED, true).apply()
            return
        }
        try {
            val loaded = parseNotesJson(file.readText())
            val cleaned = loaded.filterNot { isLegacySeedNote(it) }
            if (cleaned.size != loaded.size) {
                saveNotes(context, cleaned)
            }
            prefs.edit().putBoolean(KEY_SEED_PURGED, true).apply()
        } catch (_: Exception) {}
    }

    fun loadNotes(context: Context): List<DecoyNote> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_SEED_PURGED, false)) {
            purgeLegacySeedData(context)
        }

        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            return emptyList()
        }

        return try {
            parseNotesJson(file.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseNotesJson(jsonStr: String): List<DecoyNote> {
        val array = JSONArray(jsonStr)
        val list = mutableListOf<DecoyNote>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val rawCategory = obj.optString("category", DEFAULT_CATEGORY).trim()
            list.add(
                DecoyNote(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    timestamp = obj.optString("timestamp", ""),
                    colorHex = obj.optLong("colorHex", 0xFFF59E0B),
                    isPinned = obj.optBoolean("isPinned", false),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isLocked = obj.optBoolean("isLocked", false),
                    lockPinHash = obj.optString("lockPinHash", ""),
                    category = rawCategory.ifBlank { DEFAULT_CATEGORY }
                )
            )
        }
        return list
    }

    fun saveNotes(context: Context, notes: List<DecoyNote>) {
        try {
            val array = JSONArray()
            notes.forEach { note ->
                val obj = JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("timestamp", note.timestamp)
                    put("colorHex", note.colorHex)
                    put("isPinned", note.isPinned)
                    put("isFavorite", note.isFavorite)
                    put("isLocked", note.isLocked)
                    put("lockPinHash", note.lockPinHash)
                    put("category", note.category.ifBlank { DEFAULT_CATEGORY })
                }
                array.put(obj)
            }
            val file = File(context.filesDir, FILE_NAME)
            file.writeText(array.toString())
        } catch (_: Exception) {}
    }

    fun loadCategories(context: Context): List<String> {
        val file = File(context.filesDir, CATEGORIES_FILE_NAME)
        if (!file.exists()) {
            return BUILTIN_CATEGORIES
        }
        return try {
            val array = JSONArray(file.readText())
            val custom = mutableListOf<String>()
            for (i in 0 until array.length()) {
                val cat = array.optString(i, "").trim()
                if (cat.isNotBlank() && cat !in custom) {
                    custom.add(cat)
                }
            }
            val merged = LinkedHashSet<String>(BUILTIN_CATEGORIES)
            merged.addAll(custom)
            merged.toList()
        } catch (_: Exception) {
            BUILTIN_CATEGORIES
        }
    }

    fun saveCategories(context: Context, categories: List<String>) {
        try {
            val merged = LinkedHashSet<String>(BUILTIN_CATEGORIES)
            categories.map { it.trim() }.filter { it.isNotBlank() }.forEach { merged.add(it) }
            val array = JSONArray()
            merged.forEach { array.put(it) }
            File(context.filesDir, CATEGORIES_FILE_NAME).writeText(array.toString())
        } catch (_: Exception) {}
    }

    fun hashNotePin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("decoy_note_lock_v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyNotePin(note: DecoyNote, candidatePin: String): Boolean {
        if (!note.isLocked || note.lockPinHash.isBlank()) return true
        return note.lockPinHash == hashNotePin(candidatePin)
    }

    fun duplicateNote(original: DecoyNote, timestamp: String): DecoyNote {
        val baseTitle = original.title.ifBlank { "Untitled" }
        val copyTitle = if (baseTitle.endsWith(" (Copy)")) {
            "$baseTitle 2"
        } else {
            "$baseTitle (Copy)"
        }
        return original.copy(
            id = UUID.randomUUID().toString(),
            title = copyTitle,
            timestamp = timestamp,
            isPinned = false,
            isFavorite = false,
            isLocked = false,
            lockPinHash = ""
        )
    }

    fun formatNoteForExport(note: DecoyNote): String {
        val sb = StringBuilder()
        sb.appendLine(note.title.ifBlank { "Untitled Note" })
        sb.appendLine("Category: ${note.category.ifBlank { DEFAULT_CATEGORY }}")
        if (note.timestamp.isNotBlank()) {
            sb.appendLine("Updated: ${note.timestamp}")
        }
        sb.appendLine("----------------------------------------")
        sb.append(note.content)
        return sb.toString()
    }

    fun buildExportFileName(note: DecoyNote): String {
        val sanitized = note.title
            .trim()
            .replace(Regex("[^A-Za-z0-9._ -]"), "")
            .replace(Regex("\\s+"), "_")
            .take(48)
            .ifBlank { "Note" }
        return if (sanitized.endsWith(".txt", ignoreCase = true)) sanitized else "$sanitized.txt"
    }

    fun formatMultipleNotesForExport(notes: List<DecoyNote>): String {
        if (notes.isEmpty()) return ""
        if (notes.size == 1) return formatNoteForExport(notes.first())
        val sb = StringBuilder()
        sb.appendLine("Notes Export (${notes.size} notes)")
        sb.appendLine("========================================")
        notes.forEachIndexed { index, note ->
            if (index > 0) {
                sb.appendLine()
                sb.appendLine("========================================")
            }
            sb.appendLine()
            sb.append(formatNoteForExport(note))
            sb.appendLine()
        }
        return sb.toString().trimEnd()
    }

    fun buildBulkExportFileName(notes: List<DecoyNote>): String {
        if (notes.size == 1) return buildExportFileName(notes.first())
        return "Notes_Export_${notes.size}_notes.txt"
    }

    fun buildUniqueExportEntries(notes: List<DecoyNote>): List<Pair<String, String>> {
        val usedNames = mutableSetOf<String>()
        return notes.map { note ->
            val baseFile = buildExportFileName(note)
            val stem = baseFile.removeSuffix(".txt")
            var candidate = baseFile
            var counter = 2
            while (!usedNames.add(candidate.lowercase())) {
                candidate = "${stem}_$counter.txt"
                counter++
            }
            candidate to formatNoteForExport(note)
        }
    }
}
