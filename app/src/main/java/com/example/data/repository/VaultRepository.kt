package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AppDatabase
import com.example.data.local.PrivateAppEntity
import com.example.data.local.PrivateNoteEntity
import com.example.data.local.VaultFolderEntity
import com.example.data.local.VaultItemEntity
import com.example.data.local.VaultMediaType
import com.example.security.AppHideManager
import com.example.security.AppLockerHelper
import com.example.security.AppProtectionStatus
import com.example.security.AppVerificationResult
import com.example.security.DevicePrivacyReport
import com.example.security.HideOperationStatus
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class DecryptedNote(
    val id: Long,
    val folderId: Long?,
    val title: String,
    val content: String,
    val colorTag: Int,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class StorageStats(
    val photosBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val documentsBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val photosCount: Int = 0,
    val videosCount: Int = 0,
    val documentsCount: Int = 0,
    val audioCount: Int = 0,
    val notesCount: Int = 0
) {
    val totalVaultBytes: Long get() = photosBytes + videosBytes + documentsBytes + audioBytes
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

@Serializable
data class BackupAppRecord(
    val oldFolderId: Long?,
    val packageName: String,
    val displayName: String,
    val isWebApp: Boolean,
    val webUrl: String,
    val customIconKey: String = "",
    val isPasswordLocked: Boolean = false,
    val createdAt: Long
)

@Serializable
data class BackupManifest(
    val version: Int = 2,
    val createdAt: Long,
    val folders: List<BackupFolderRecord>,
    val notes: List<BackupNoteRecord>,
    val items: List<BackupItemRecord>,
    val apps: List<BackupAppRecord> = emptyList()
)

@Serializable
data class BackupFolderRecord(
    val oldId: Long,
    val name: String,
    val colorIndex: Int,
    val iconIndex: Int,
    val createdAt: Long
)

@Serializable
data class BackupNoteRecord(
    val oldFolderId: Long?,
    val title: String,
    val content: String,
    val colorTag: Int,
    val isPinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupItemRecord(
    val oldFolderId: Long?,
    val type: String,
    val displayName: String,
    val entryFileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val createdAt: Long
)

class VaultRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val crypto: VaultCryptoManager,
    val appHideManager: AppHideManager = AppHideManager(context)
) {
    private val folderDao = db.vaultFolderDao()
    private val itemDao = db.vaultItemDao()
    private val noteDao = db.privateNoteDao()
    private val appDao = db.privateAppDao()
    private val json = Json { ignoreUnknownKeys = true }

    private val vaultDir: File = File(context.filesDir, "private_vault").apply {
        if (!exists()) mkdirs()
        ensureNoMedia(this)
    }

    private val tempPreviewDir: File = File(context.cacheDir, "vault_temp_preview").apply {
        if (!exists()) mkdirs()
        ensureNoMedia(this)
    }

    private val customBgDir: File = File(context.filesDir, "custom_backgrounds").apply {
        if (!exists()) mkdirs()
        ensureNoMedia(this)
    }

    private fun ensureNoMedia(dir: File) {
        val noMedia = File(dir, ".nomedia")
        if (!noMedia.exists()) {
            runCatching { noMedia.createNewFile() }
        }
    }

    val folders: Flow<List<VaultFolderEntity>> = folderDao.observeFolders()

    val mediaItems: Flow<List<VaultItemEntity>> = itemDao.observeItemsByTypes(
        listOf(VaultMediaType.PHOTO.name, VaultMediaType.VIDEO.name)
    )

    val documentItems: Flow<List<VaultItemEntity>> = itemDao.observeItemsByTypes(
        listOf(VaultMediaType.DOCUMENT.name)
    )

    val audioItems: Flow<List<VaultItemEntity>> = itemDao.observeItemsByTypes(
        listOf(VaultMediaType.AUDIO.name)
    )

    val allItems: Flow<List<VaultItemEntity>> = itemDao.observeAllItems()

    val privateApps: Flow<List<PrivateAppEntity>> = appDao.observePrivateApps()

    val decryptedNotes: Flow<List<DecryptedNote>> = noteDao.observeNotes().map { list ->
        list.map { entity ->
            DecryptedNote(
                id = entity.id,
                folderId = entity.folderId,
                title = runCatching { crypto.decryptText(entity.encryptedTitle) }.getOrDefault("Nota cifrada"),
                content = runCatching { crypto.decryptText(entity.encryptedContent) }.getOrDefault(""),
                colorTag = entity.colorTag,
                isPinned = entity.isPinned,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt
            )
        }
    }

    suspend fun createFolder(name: String, colorIndex: Int, iconIndex: Int) = withContext(Dispatchers.IO) {
        folderDao.insert(
            VaultFolderEntity(
                name = name.trim(),
                colorIndex = colorIndex,
                iconIndex = iconIndex
            )
        )
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        itemDao.clearFolderReference(folderId)
        noteDao.clearFolderReference(folderId)
        appDao.clearFolderReference(folderId)
        folderDao.deleteById(folderId)
    }

    suspend fun getInstalledLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val savedPackages = appDao.getAllPrivateAppsOnce()
            .filter { !it.isWebApp }
            .map { it.packageName }
            .toSet()

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(mainIntent, 0)
        resolved
            .asSequence()
            .filter {
                val pkg = it.activityInfo.packageName
                pkg != context.packageName && pkg !in savedPackages
            }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                InstalledAppInfo(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = info.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    suspend fun getPrivateAppById(id: Long): PrivateAppEntity? = withContext(Dispatchers.IO) {
        appDao.getById(id)
    }

    suspend fun getPrivateAppByPackageName(packageName: String): PrivateAppEntity? = withContext(Dispatchers.IO) {
        appDao.getByPackageName(packageName)
    }

    suspend fun saveInstalledApp(
        packageName: String,
        displayName: String,
        folderId: Long?,
        requestSystemHide: Boolean = true
    ): AppVerificationResult = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim().ifEmpty { packageName }
        if (requestSystemHide && appHideManager.canHideSystemApps()) {
            appHideManager.hideAppInSystem(packageName)
        }
        val verification = appHideManager.verifyApp(
            packageName = packageName,
            isWebApp = false,
            shouldHideInSystem = requestSystemHide
        )

        val existing = appDao.getByPackageName(packageName)
        if (existing == null) {
            appDao.insert(
                PrivateAppEntity(
                    folderId = folderId,
                    packageName = packageName,
                    displayName = cleanName,
                    isWebApp = false,
                    webUrl = "",
                    shouldHideInSystem = requestSystemHide,
                    lastVerifiedStatus = verification.status.name,
                    lastVerifiedAt = verification.checkedAt
                )
            )
        } else {
            appDao.insert(
                existing.copy(
                    folderId = folderId ?: existing.folderId,
                    displayName = cleanName,
                    shouldHideInSystem = requestSystemHide,
                    lastVerifiedStatus = verification.status.name,
                    lastVerifiedAt = verification.checkedAt
                )
            )
        }
        verification
    }

    suspend fun saveWebApp(displayName: String, url: String, folderId: Long?): Long = withContext(Dispatchers.IO) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val now = System.currentTimeMillis()
        appDao.insert(
            PrivateAppEntity(
                folderId = folderId,
                packageName = "webapp:${UUID.randomUUID()}",
                displayName = displayName.trim().ifEmpty { normalized },
                isWebApp = true,
                webUrl = normalized,
                shouldHideInSystem = false,
                lastVerifiedStatus = AppProtectionStatus.PROTEGIDA.name,
                lastVerifiedAt = now
            )
        )
    }

    suspend fun customizePrivateApp(
        appId: Long,
        displayName: String,
        customIconKey: String,
        isPasswordLocked: Boolean,
        newPassword: String?,
        clearCustomPassword: Boolean
    ): PrivateAppEntity? = withContext(Dispatchers.IO) {
        val existing = appDao.getById(appId) ?: return@withContext null
        val cleanName = displayName.trim().ifEmpty { existing.displayName }

        val (finalSalt, finalHash) = when {
            !isPasswordLocked -> "" to ""
            !newPassword.isNullOrBlank() -> {
                val salt = crypto.generateSaltBase64()
                val hash = crypto.hashSecret(newPassword, salt)
                salt to hash
            }
            clearCustomPassword -> "" to ""
            else -> existing.passwordSalt to existing.passwordHash
        }

        if (existing.customIconKey != customIconKey && existing.customIconKey.startsWith("FILE:")) {
            com.example.security.AppAliasIconManager(context).deleteCustomAppIconFile(existing.customIconKey)
        }

        appDao.updateCustomization(
            id = appId,
            displayName = cleanName,
            customIconKey = customIconKey,
            isPasswordLocked = isPasswordLocked,
            passwordSalt = finalSalt,
            passwordHash = finalHash
        )
        AppLockerHelper.syncLockerServiceState(context)
        appDao.getById(appId)
    }

    fun verifyPrivateAppPassword(app: PrivateAppEntity, candidatePassword: String): Boolean {
        if (app.passwordHash.isBlank() || app.passwordSalt.isBlank() || candidatePassword.isEmpty()) {
            return false
        }
        val actual = crypto.hashSecret(candidatePassword, app.passwordSalt)
        return crypto.constantTimeEquals(app.passwordHash, actual)
    }

    suspend fun updateAppHideMode(
        app: PrivateAppEntity,
        requestSystemHide: Boolean
    ): AppVerificationResult = withContext(Dispatchers.IO) {
        if (!app.isWebApp && appHideManager.canHideSystemApps()) {
            if (requestSystemHide) {
                appHideManager.hideAppInSystem(app.packageName)
            } else {
                appHideManager.unhideAppInSystem(app.packageName)
            }
        }
        val verification = appHideManager.verifyApp(
            packageName = app.packageName,
            isWebApp = app.isWebApp,
            shouldHideInSystem = requestSystemHide
        )
        appDao.updateHideIntentAndStatus(
            id = app.id,
            shouldHide = requestSystemHide,
            status = verification.status.name,
            checkedAt = verification.checkedAt
        )
        verification
    }

    suspend fun verifySingleApp(app: PrivateAppEntity): AppVerificationResult = withContext(Dispatchers.IO) {
        if (!app.isWebApp && app.shouldHideInSystem && appHideManager.canHideSystemApps()) {
            appHideManager.hideAppInSystem(app.packageName)
        }
        val verification = appHideManager.verifyApp(
            packageName = app.packageName,
            isWebApp = app.isWebApp,
            shouldHideInSystem = app.shouldHideInSystem
        )
        appDao.updateVerificationStatus(
            id = app.id,
            status = verification.status.name,
            checkedAt = verification.checkedAt
        )
        verification
    }

    suspend fun deletePrivateApp(app: PrivateAppEntity): HideOperationStatus = withContext(Dispatchers.IO) {
        val status = if (!app.isWebApp && appHideManager.canHideSystemApps()) {
            appHideManager.unhideAppInSystem(app.packageName)
        } else {
            HideOperationStatus.NOT_DEVICE_OWNER
        }
        if (app.customIconKey.startsWith("FILE:")) {
            com.example.security.AppAliasIconManager(context).deleteCustomAppIconFile(app.customIconKey)
        }
        appDao.deleteById(app.id)
        AppLockerHelper.syncLockerServiceState(context)
        status
    }

    suspend fun syncSystemHiddenStates(): Pair<DevicePrivacyReport, Map<Long, AppVerificationResult>> =
        withContext(Dispatchers.IO) {
            appHideManager.rehideTemporarilyUnhiddenApp()
            val report = appHideManager.getDevicePrivacyReport()
            val apps = appDao.getAllPrivateAppsOnce()
            val statusMap = mutableMapOf<Long, AppVerificationResult>()

            apps.forEach { app ->
                if (!app.isWebApp && report.canHideInstalledAppsFromCalculator && app.shouldHideInSystem) {
                    appHideManager.hideAppInSystem(app.packageName)
                }
                val verification = appHideManager.verifyApp(
                    packageName = app.packageName,
                    isWebApp = app.isWebApp,
                    shouldHideInSystem = app.shouldHideInSystem
                )
                statusMap[app.id] = verification
                if (app.lastVerifiedStatus != verification.status.name || app.lastVerifiedAt == 0L) {
                    appDao.updateVerificationStatus(
                        id = app.id,
                        status = verification.status.name,
                        checkedAt = verification.checkedAt
                    )
                }
            }
            AppLockerHelper.syncLockerServiceState(context)
            report to statusMap
        }

    suspend fun moveItemToFolder(itemId: Long, folderId: Long?) = withContext(Dispatchers.IO) {
        itemDao.moveToFolder(itemId, folderId)
    }

    suspend fun saveNote(
        id: Long = 0L,
        folderId: Long?,
        title: String,
        content: String,
        colorTag: Int,
        isPinned: Boolean
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val encTitle = crypto.encryptText(title.ifBlank { "Sin título" })
        val encContent = crypto.encryptText(content)
        if (id == 0L) {
            noteDao.insert(
                PrivateNoteEntity(
                    folderId = folderId,
                    encryptedTitle = encTitle,
                    encryptedContent = encContent,
                    colorTag = colorTag,
                    isPinned = isPinned,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            noteDao.update(
                PrivateNoteEntity(
                    id = id,
                    folderId = folderId,
                    encryptedTitle = encTitle,
                    encryptedContent = encContent,
                    colorTag = colorTag,
                    isPinned = isPinned,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun togglePinNote(note: DecryptedNote) = withContext(Dispatchers.IO) {
        saveNote(
            id = note.id,
            folderId = note.folderId,
            title = note.title,
            content = note.content,
            colorTag = note.colorTag,
            isPinned = !note.isPinned
        )
    }

    suspend fun deleteNote(noteId: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteById(noteId)
    }

    suspend fun importUri(
        uri: Uri,
        forcedType: VaultMediaType? = null,
        folderId: Long? = null
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val displayName = resolveDisplayName(uri) ?: "archivo_${System.currentTimeMillis()}"
        val resolvedType = forcedType ?: when {
            mimeType.startsWith("image/") -> VaultMediaType.PHOTO
            mimeType.startsWith("video/") -> VaultMediaType.VIDEO
            mimeType.startsWith("audio/") -> VaultMediaType.AUDIO
            else -> VaultMediaType.DOCUMENT
        }

        val durationMs = if (resolvedType == VaultMediaType.AUDIO || resolvedType == VaultMediaType.VIDEO) {
            extractDurationMs(uri)
        } else 0L

        val encFileName = "${UUID.randomUUID()}.enc"
        val destFile = File(vaultDir, encFileName)
        val plainSize = resolver.openInputStream(uri)?.use { input ->
            crypto.encryptStreamToFile(input, destFile)
        } ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado")

        val entity = VaultItemEntity(
            folderId = folderId,
            type = resolvedType.name,
            displayName = displayName,
            encryptedFileName = encFileName,
            mimeType = mimeType,
            sizeBytes = plainSize,
            durationMs = durationMs
        )
        val newId = itemDao.insert(entity)
        entity.copy(id = newId)
    }

    suspend fun importCustomWallpaper(uri: Uri): String = withContext(Dispatchers.IO) {
        val fileName = "wallpaper_${System.currentTimeMillis()}.enc"
        val destFile = File(customBgDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            crypto.encryptStreamToFile(input, destFile)
        } ?: throw IllegalStateException("No se pudo importar la imagen")
        fileName
    }

    suspend fun loadCustomWallpaperBitmap(fileName: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(customBgDir, fileName)
        if (!file.exists()) return@withContext null
        runCatching {
            val bytes = crypto.decryptFileToBytes(file)
            decodeSampledBitmap(bytes, maxDim = 1600)
        }.getOrNull()
    }

    suspend fun decryptBitmap(item: VaultItemEntity, maxDim: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(vaultDir, item.encryptedFileName)
        if (!file.exists()) return@withContext null
        runCatching {
            val bytes = crypto.decryptFileToBytes(file)
            decodeSampledBitmap(bytes, maxDim)
        }.getOrNull()
    }

    suspend fun decryptTextPreview(item: VaultItemEntity, maxChars: Int = 40_000): String = withContext(Dispatchers.IO) {
        val file = File(vaultDir, item.encryptedFileName)
        if (!file.exists()) return@withContext ""
        val bytes = crypto.decryptFileToBytes(file)
        val text = String(bytes, Charsets.UTF_8)
        if (text.length > maxChars) text.take(maxChars) + "\n\n... (contenido truncado para vista previa)"
        else text
    }

    suspend fun decryptToTempFile(item: VaultItemEntity): File = withContext(Dispatchers.IO) {
        val encryptedFile = File(vaultDir, item.encryptedFileName)
        val ext = item.displayName.substringAfterLast('.', "bin").take(8)
        val tempFile = File(tempPreviewDir, "tmp_${item.id}_${System.currentTimeMillis()}.$ext")
        tempFile.outputStream().buffered().use { out ->
            crypto.decryptFileToStream(encryptedFile, out)
        }
        tempFile
    }

    suspend fun exportItemToUri(item: VaultItemEntity, destUri: Uri) = withContext(Dispatchers.IO) {
        val encryptedFile = File(vaultDir, item.encryptedFileName)
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            crypto.decryptFileToStream(encryptedFile, out)
        } ?: throw IllegalStateException("No se pudo escribir en el destino seleccionado")
    }

    suspend fun deleteItem(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        val file = File(vaultDir, item.encryptedFileName)
        if (file.exists()) file.delete()
        itemDao.deleteById(item.id)
    }

    suspend fun clearTempCache() = withContext(Dispatchers.IO) {
        tempPreviewDir.listFiles()?.forEach { file ->
            if (file.name != ".nomedia") file.delete()
        }
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val items = itemDao.getAllItemsOnce()
        val notes = noteDao.getAllNotesOnce()
        var pBytes = 0L; var pCount = 0
        var vBytes = 0L; var vCount = 0
        var dBytes = 0L; var dCount = 0
        var aBytes = 0L; var aCount = 0

        items.forEach { item ->
            when (item.type) {
                VaultMediaType.PHOTO.name -> { pBytes += item.sizeBytes; pCount++ }
                VaultMediaType.VIDEO.name -> { vBytes += item.sizeBytes; vCount++ }
                VaultMediaType.DOCUMENT.name -> { dBytes += item.sizeBytes; dCount++ }
                VaultMediaType.AUDIO.name -> { aBytes += item.sizeBytes; aCount++ }
            }
        }
        val cacheBytes = tempPreviewDir.listFiles()
            ?.filter { it.name != ".nomedia" }
            ?.sumOf { it.length() } ?: 0L

        StorageStats(
            photosBytes = pBytes,
            videosBytes = vBytes,
            documentsBytes = dBytes,
            audioBytes = aBytes,
            cacheBytes = cacheBytes,
            photosCount = pCount,
            videosCount = vCount,
            documentsCount = dCount,
            audioCount = aCount,
            notesCount = notes.size
        )
    }

    suspend fun exportEncryptedBackup(destUri: Uri, backupPassword: String) = withContext(Dispatchers.IO) {
        val foldersList = folderDao.getAllFoldersOnce()
        val notesList = noteDao.getAllNotesOnce()
        val itemsList = itemDao.getAllItemsOnce()
        val appsList = appDao.getAllPrivateAppsOnce()

        val manifest = BackupManifest(
            createdAt = System.currentTimeMillis(),
            folders = foldersList.map {
                BackupFolderRecord(it.id, it.name, it.colorIndex, it.iconIndex, it.createdAt)
            },
            notes = notesList.map {
                BackupNoteRecord(
                    oldFolderId = it.folderId,
                    title = runCatching { crypto.decryptText(it.encryptedTitle) }.getOrDefault(""),
                    content = runCatching { crypto.decryptText(it.encryptedContent) }.getOrDefault(""),
                    colorTag = it.colorTag,
                    isPinned = it.isPinned,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            items = itemsList.map {
                BackupItemRecord(
                    oldFolderId = it.folderId,
                    type = it.type,
                    displayName = it.displayName,
                    entryFileName = "files/${it.encryptedFileName}",
                    mimeType = it.mimeType,
                    sizeBytes = it.sizeBytes,
                    durationMs = it.durationMs,
                    createdAt = it.createdAt
                )
            },
            apps = appsList.map {
                BackupAppRecord(
                    oldFolderId = it.folderId,
                    packageName = it.packageName,
                    displayName = it.displayName,
                    isWebApp = it.isWebApp,
                    webUrl = it.webUrl,
                    customIconKey = it.customIconKey,
                    isPasswordLocked = it.isPasswordLocked,
                    createdAt = it.createdAt
                )
            }
        )

        context.contentResolver.openOutputStream(destUri)?.use { rawOut ->
            crypto.createPasswordCipherForBackup(backupPassword, rawOut).use { cipherOut ->
                ZipOutputStream(cipherOut).use { zip ->
                    zip.putNextEntry(ZipEntry("manifest.json"))
                    zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    itemsList.forEach { item ->
                        val encFile = File(vaultDir, item.encryptedFileName)
                        if (encFile.exists()) {
                            zip.putNextEntry(ZipEntry("files/${item.encryptedFileName}"))
                            crypto.decryptFileToStream(encFile, zip)
                            zip.closeEntry()
                        }
                    }
                    zip.finish()
                }
            }
        } ?: throw IllegalStateException("No se pudo crear el archivo de copia de seguridad")
    }

    suspend fun restoreEncryptedBackup(sourceUri: Uri, backupPassword: String): Int = withContext(Dispatchers.IO) {
        var restoredCount = 0
        var manifest: BackupManifest? = null
        val extractedTempFiles = mutableMapOf<String, File>()

        try {
            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                crypto.openPasswordCipherForRestore(backupPassword, rawIn).use { cipherIn ->
                    ZipInputStream(cipherIn).use { zip ->
                        while (true) {
                            val entry = zip.nextEntry ?: break
                            if (entry.name == "manifest.json") {
                                val bytes = zip.readBytes()
                                manifest = json.decodeFromString<BackupManifest>(String(bytes, Charsets.UTF_8))
                            } else if (entry.name.startsWith("files/")) {
                                val tempOut = File(tempPreviewDir, "restore_${UUID.randomUUID()}.tmp")
                                tempOut.outputStream().buffered().use { out ->
                                    val buf = ByteArray(16 * 1024)
                                    while (true) {
                                        val r = zip.read(buf)
                                        if (r == -1) break
                                        out.write(buf, 0, r)
                                    }
                                }
                                extractedTempFiles[entry.name] = tempOut
                            }
                            zip.closeEntry()
                        }
                    }
                }
            } ?: throw IllegalStateException("No se pudo leer la copia de seguridad")

            val loadedManifest = manifest ?: throw IllegalStateException("Copia de seguridad inválida o contraseña incorrecta")

            val folderMap = mutableMapOf<Long, Long>()
            loadedManifest.folders.forEach { f ->
                val newId = folderDao.insert(
                    VaultFolderEntity(
                        name = f.name,
                        colorIndex = f.colorIndex,
                        iconIndex = f.iconIndex,
                        createdAt = f.createdAt
                    )
                )
                folderMap[f.oldId] = newId
                restoredCount++
            }

            loadedManifest.notes.forEach { n ->
                noteDao.insert(
                    PrivateNoteEntity(
                        folderId = n.oldFolderId?.let { folderMap[it] },
                        encryptedTitle = crypto.encryptText(n.title),
                        encryptedContent = crypto.encryptText(n.content),
                        colorTag = n.colorTag,
                        isPinned = n.isPinned,
                        createdAt = n.createdAt,
                        updatedAt = n.updatedAt
                    )
                )
                restoredCount++
            }

            loadedManifest.items.forEach { itemRec ->
                val tempPlain = extractedTempFiles[itemRec.entryFileName]
                if (tempPlain != null && tempPlain.exists()) {
                    val newEncName = "${UUID.randomUUID()}.enc"
                    val destFile = File(vaultDir, newEncName)
                    val size = tempPlain.inputStream().buffered().use { input ->
                        crypto.encryptStreamToFile(input, destFile)
                    }
                    itemDao.insert(
                        VaultItemEntity(
                            folderId = itemRec.oldFolderId?.let { folderMap[it] },
                            type = itemRec.type,
                            displayName = itemRec.displayName,
                            encryptedFileName = newEncName,
                            mimeType = itemRec.mimeType,
                            sizeBytes = size,
                            durationMs = itemRec.durationMs,
                            createdAt = itemRec.createdAt
                        )
                    )
                    restoredCount++
                }
            }

            loadedManifest.apps.forEach { appRec ->
                appDao.insert(
                    PrivateAppEntity(
                        folderId = appRec.oldFolderId?.let { folderMap[it] },
                        packageName = appRec.packageName,
                        displayName = appRec.displayName,
                        isWebApp = appRec.isWebApp,
                        webUrl = appRec.webUrl,
                        customIconKey = appRec.customIconKey,
                        isPasswordLocked = appRec.isPasswordLocked,
                        createdAt = appRec.createdAt
                    )
                )
                restoredCount++
            }
        } finally {
            extractedTempFiles.values.forEach { if (it.exists()) it.delete() }
        }
        AppLockerHelper.syncLockerServiceState(context)
        restoredCount
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(ByteArrayInputStream(bytes), null, opts)
        var sampleSize = 1
        val maxSide = maxOf(opts.outWidth, opts.outHeight)
        while (maxSide / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565 // Lightweight memory footprint for low/mid-range phones
        }
        return BitmapFactory.decodeStream(ByteArrayInputStream(bytes), null, decodeOpts)
    }
}
