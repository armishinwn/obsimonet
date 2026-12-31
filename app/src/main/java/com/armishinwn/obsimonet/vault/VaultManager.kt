package com.armishinwn.obsimonet.vault

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

sealed interface VaultState {
    data object NotSelected : VaultState
    data object PermissionLost : VaultState
    data class MissingObsidianDir(
        val uri: Uri,
        val folderName: String,
    ) : VaultState

    data class Ready(
        val uri: Uri,
        val vaultName: String,
        val snippetInstalled: Boolean,
        val snippetFileName: String,
        val snippetBaseName: String,
        val installedCssContent: String?,
        val isSnippetActive: Boolean,
        val otherActiveSnippetsCount: Int,
        val lastModifiedMillis: Long? = null,
    ) : VaultState
}

sealed interface VaultOperationResult {
    data class Success(val vaultName: String, val snippetFileName: String) : VaultOperationResult
    data class Failure(val reason: String) : VaultOperationResult
}

/**
 * Privacy-first Obsidian Vault manager powered strictly by Android's
 * Storage Access Framework (SAF).
 */
class VaultManager(private val context: Context) {

    fun persistPermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
    }

    fun releasePermission(uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.releasePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Permission already revoked
        }
    }

    suspend fun inspectVault(
        uriString: String?,
        snippetBaseName: String,
        snippetFileName: String,
    ): VaultState = withContext(Dispatchers.IO) {
        if (uriString.isNullOrBlank()) return@withContext VaultState.NotSelected
        val uri = Uri.parse(uriString)

        val hasPermission = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission && it.isWritePermission
        }
        if (!hasPermission) return@withContext VaultState.PermissionLost

        val rootDir = DocumentFile.fromTreeUri(context, uri)
            ?: return@withContext VaultState.PermissionLost
        if (!rootDir.exists() || !rootDir.isDirectory) {
            return@withContext VaultState.PermissionLost
        }

        val vaultName = rootDir.name ?: extractFallbackName(uri)
        val obsidianDir = rootDir.findFile(".obsidian")
        if (obsidianDir == null || !obsidianDir.isDirectory) {
            return@withContext VaultState.MissingObsidianDir(uri = uri, folderName = vaultName)
        }

        val snippetsDir = obsidianDir.findFile("snippets")
        val existingSnippet = if (snippetsDir != null && snippetsDir.isDirectory) {
            snippetsDir.findFile(snippetFileName)
        } else null

        val installedContent = if (existingSnippet != null && existingSnippet.isFile) {
            readTextSafely(existingSnippet.uri)
        } else null

        val (isActive, otherCount) = inspectAppearanceJson(obsidianDir, snippetBaseName)

        VaultState.Ready(
            uri = uri,
            vaultName = vaultName,
            snippetInstalled = existingSnippet != null && existingSnippet.isFile,
            snippetFileName = snippetFileName,
            snippetBaseName = snippetBaseName,
            installedCssContent = installedContent,
            isSnippetActive = isActive,
            otherActiveSnippetsCount = otherCount,
            lastModifiedMillis = existingSnippet?.lastModified()?.takeIf { it > 0L },
        )
    }

    suspend fun injectSnippet(
        uri: Uri,
        snippetFileName: String,
        cssContent: String,
    ): VaultOperationResult = withContext(Dispatchers.IO) {
        try {
            val rootDir = DocumentFile.fromTreeUri(context, uri)
                ?: return@withContext VaultOperationResult.Failure("Cannot open selected folder")

            val vaultName = rootDir.name ?: extractFallbackName(uri)
            val obsidianDir = rootDir.findFile(".obsidian")
            if (obsidianDir == null || !obsidianDir.isDirectory) {
                return@withContext VaultOperationResult.Failure(".obsidian directory not found")
            }

            val snippetsDir = obsidianDir.findFile("snippets")
                ?.takeIf { it.isDirectory }
                ?: obsidianDir.createDirectory("snippets")
                ?: return@withContext VaultOperationResult.Failure("Could not create .obsidian/snippets")

            val targetDoc = snippetsDir.findFile(snippetFileName)
                ?: createDocumentExact(snippetsDir, "text/css", snippetFileName)
                ?: return@withContext VaultOperationResult.Failure("Could not create $snippetFileName")

            writeTextTruncated(targetDoc.uri, cssContent)
                ?: return@withContext VaultOperationResult.Failure("Could not write to $snippetFileName")

            VaultOperationResult.Success(
                vaultName = vaultName,
                snippetFileName = targetDoc.name ?: snippetFileName,
            )
        } catch (e: Exception) {
            VaultOperationResult.Failure(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    /**
     * Activates the ObsiMonet snippet in `.obsidian/appearance.json` by setting
     * `"enabledCssSnippets": [snippetBaseName]`, preserving all other Obsidian appearance
     * settings while disabling conflicting CSS snippets.
     */
    suspend fun activateSnippetExclusive(
        uri: Uri,
        snippetBaseName: String,
        snippetFileName: String,
    ): VaultOperationResult = withContext(Dispatchers.IO) {
        try {
            val rootDir = DocumentFile.fromTreeUri(context, uri)
                ?: return@withContext VaultOperationResult.Failure("Cannot open selected folder")

            val vaultName = rootDir.name ?: extractFallbackName(uri)
            val obsidianDir = rootDir.findFile(".obsidian")
            if (obsidianDir == null || !obsidianDir.isDirectory) {
                return@withContext VaultOperationResult.Failure(".obsidian directory not found")
            }

            val appearanceDoc = obsidianDir.findFile("appearance.json")
                ?: createDocumentExact(obsidianDir, "application/json", "appearance.json")
                ?: return@withContext VaultOperationResult.Failure("Could not create appearance.json")

            val existingRaw = readTextSafely(appearanceDoc.uri)?.trim().orEmpty()
            val updatedJson = buildActivatedAppearanceJson(existingRaw, snippetBaseName)

            writeTextTruncated(appearanceDoc.uri, updatedJson)
                ?: return@withContext VaultOperationResult.Failure("Could not write appearance.json")

            VaultOperationResult.Success(
                vaultName = vaultName,
                snippetFileName = snippetFileName,
            )
        } catch (e: Exception) {
            VaultOperationResult.Failure(e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    private fun inspectAppearanceJson(
        obsidianDir: DocumentFile,
        snippetBaseName: String,
    ): Pair<Boolean, Int> {
        val appearanceDoc = obsidianDir.findFile("appearance.json") ?: return false to 0
        val raw = readTextSafely(appearanceDoc.uri) ?: return false to 0
        return parseEnabledSnippetsState(raw, snippetBaseName)
    }

    private fun createDocumentExact(
        parentDir: DocumentFile,
        mimeType: String,
        fileName: String,
    ): DocumentFile? {
        val created = parentDir.createFile(mimeType, fileName) ?: return null
        val actualName = created.name
        if (actualName != null && actualName != fileName) {
            created.renameTo(fileName)
        }
        return parentDir.findFile(fileName) ?: created
    }

    private fun readTextSafely(uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        }
    } catch (_: Exception) {
        null
    }

    private fun writeTextTruncated(uri: Uri, content: String): Unit? {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: context.contentResolver.openOutputStream(uri)
            ?: return null
        stream.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
        return Unit
    }

    fun createExportShareIntent(snippetFileName: String, cssContent: String): Intent {
        val dir = File(context.cacheDir, "snippets").apply { mkdirs() }
        val file = File(dir, snippetFileName)
        file.writeText(cssContent, Charsets.UTF_8)

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/css"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TITLE, snippetFileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun extractFallbackName(uri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        return docId?.substringAfterLast('/')?.substringAfterLast(':')?.ifBlank { "Obsidian" }
            ?: "Obsidian"
    }

    companion object {
        internal fun parseEnabledSnippetsState(
            rawJson: String,
            snippetBaseName: String,
        ): Pair<Boolean, Int> {
            return try {
                val obj = JSONObject(rawJson)
                val arr = obj.optJSONArray("enabledCssSnippets") ?: return false to 0
                var hasOurs = false
                var others = 0
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item == snippetBaseName) {
                        hasOurs = true
                    } else if (item.isNotBlank()) {
                        others++
                    }
                }
                hasOurs to others
            } catch (_: Exception) {
                false to 0
            }
        }

        internal fun buildActivatedAppearanceJson(
            existingRawJson: String,
            snippetBaseName: String,
        ): String {
            val json = if (existingRawJson.isNotBlank()) {
                try {
                    JSONObject(existingRawJson)
                } catch (_: Exception) {
                    JSONObject()
                }
            } else {
                JSONObject()
            }
            json.put("enabledCssSnippets", JSONArray().put(snippetBaseName))
            return json.toString(2) + "\n"
        }
    }
}
