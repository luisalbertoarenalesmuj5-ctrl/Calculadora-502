package com.example.ui.vault

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PrivateAppEntity
import com.example.data.local.VaultFolderEntity
import com.example.data.local.VaultItemEntity
import com.example.data.local.VaultMediaType
import com.example.data.preferences.AccentPalette
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.BackgroundStyle
import com.example.data.preferences.CalculatorStyle
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.VaultIconStyle
import com.example.data.repository.DecryptedNote
import com.example.data.repository.InstalledAppInfo
import com.example.data.repository.StorageStats
import com.example.data.repository.VaultRepository
import com.example.security.AppProtectionStatus
import com.example.security.AppVerificationResult
import com.example.security.DevicePrivacyReport
import com.example.security.HideOperationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AudioPlayerState(
    val currentTrack: VaultItemEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isShuffle: Boolean = false,
    val isRepeat: Boolean = false
)

class VaultViewModel(
    private val vaultRepo: VaultRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    val folders: StateFlow<List<VaultFolderEntity>> = vaultRepo.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaItems: StateFlow<List<VaultItemEntity>> = vaultRepo.mediaItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documentItems: StateFlow<List<VaultItemEntity>> = vaultRepo.documentItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioItems: StateFlow<List<VaultItemEntity>> = vaultRepo.audioItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<DecryptedNote>> = vaultRepo.decryptedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val privateApps: StateFlow<List<PrivateAppEntity>> = vaultRepo.privateApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _devicePrivacyReport = MutableStateFlow(vaultRepo.appHideManager.getDevicePrivacyReport())
    val devicePrivacyReport: StateFlow<DevicePrivacyReport> = _devicePrivacyReport.asStateFlow()

    private val _verificationMap = MutableStateFlow<Map<Long, AppVerificationResult>>(emptyMap())
    val verificationMap: StateFlow<Map<Long, AppVerificationResult>> = _verificationMap.asStateFlow()

    init {
        syncAppsState()
    }

    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    val selectedFolderId: StateFlow<Long?> = _selectedFolderId.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _audioState = MutableStateFlow(AudioPlayerState())
    val audioState: StateFlow<AudioPlayerState> = _audioState.asStateFlow()

    private val _customWallpaperBitmap = MutableStateFlow<Bitmap?>(null)
    val customWallpaperBitmap: StateFlow<Bitmap?> = _customWallpaperBitmap.asStateFlow()

    // Lightweight thumbnail LRU cache (8 MB max) for smooth scrolling on low/mid-range phones
    private val thumbnailCache = object : LruCache<Long, Bitmap>(8 * 1024) {
        override fun sizeOf(key: Long, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private var mediaPlayer: MediaPlayer? = null
    private var activeTempAudioFile: File? = null
    private var progressJob: Job? = null

    fun selectFolder(folderId: Long?) {
        _selectedFolderId.value = folderId
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun loadCustomWallpaper(fileName: String?) {
        if (fileName == null) {
            _customWallpaperBitmap.value = null
            return
        }
        viewModelScope.launch {
            _customWallpaperBitmap.value = vaultRepo.loadCustomWallpaperBitmap(fileName)
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                _isBusy.value = true
                val fileName = vaultRepo.importCustomWallpaper(uri)
                prefsRepo.setCustomBackgroundFileName(fileName)
                prefsRepo.setBackgroundStyle(BackgroundStyle.CUSTOM_IMAGE)
                _customWallpaperBitmap.value = vaultRepo.loadCustomWallpaperBitmap(fileName)
                _statusMessage.value = "Fondo personalizado aplicado"
            }.onFailure {
                _statusMessage.value = "Error al importar fondo: ${it.message}"
            }
            _isBusy.value = false
        }
    }

    fun createFolder(name: String, colorIndex: Int, iconIndex: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            vaultRepo.createFolder(name, colorIndex, iconIndex)
            _statusMessage.value = "Carpeta \"$name\" creada"
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            if (_selectedFolderId.value == folderId) _selectedFolderId.value = null
            vaultRepo.deleteFolder(folderId)
            _statusMessage.value = "Carpeta eliminada (archivos conservados)"
        }
    }

    fun moveItemToFolder(itemId: Long, folderId: Long?) {
        viewModelScope.launch {
            vaultRepo.moveItemToFolder(itemId, folderId)
            _statusMessage.value = "Archivo movido"
        }
    }

    fun importUris(uris: List<Uri>, forcedType: VaultMediaType? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            var count = 0
            val folderId = _selectedFolderId.value
            uris.forEach { uri ->
                runCatching {
                    vaultRepo.importUri(uri, forcedType = forcedType, folderId = folderId)
                    count++
                }
            }
            _isBusy.value = false
            refreshStorageStats()
            _statusMessage.value = if (count > 0) {
                "$count archivo(s) cifrado(s) y guardado(s)"
            } else {
                "No se pudieron importar los archivos"
            }
        }
    }

    suspend fun getThumbnail(item: VaultItemEntity): Bitmap? {
        thumbnailCache.get(item.id)?.let { return it }
        val bmp = vaultRepo.decryptBitmap(item, maxDim = 420)
        if (bmp != null) thumbnailCache.put(item.id, bmp)
        return bmp
    }

    suspend fun getFullImage(item: VaultItemEntity): Bitmap? {
        return vaultRepo.decryptBitmap(item, maxDim = 1800)
    }

    suspend fun getTextPreview(item: VaultItemEntity): String {
        return vaultRepo.decryptTextPreview(item)
    }

    suspend fun createTempDecryptedFile(item: VaultItemEntity): File {
        return vaultRepo.decryptToTempFile(item)
    }

    fun exportItem(item: VaultItemEntity, destUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                vaultRepo.exportItemToUri(item, destUri)
                _statusMessage.value = "Exportado de forma segura"
            }.onFailure {
                _statusMessage.value = "Error al exportar: ${it.message}"
            }
            _isBusy.value = false
        }
    }

    fun deleteItem(item: VaultItemEntity) {
        viewModelScope.launch {
            if (_audioState.value.currentTrack?.id == item.id) {
                stopAudioPlayback()
            }
            thumbnailCache.remove(item.id)
            vaultRepo.deleteItem(item)
            refreshStorageStats()
            _statusMessage.value = "Archivo eliminado de la bóveda"
        }
    }

    fun saveNote(id: Long = 0L, folderId: Long?, title: String, content: String, colorTag: Int, isPinned: Boolean) {
        viewModelScope.launch {
            vaultRepo.saveNote(id, folderId, title, content, colorTag, isPinned)
            refreshStorageStats()
            _statusMessage.value = "Nota privada cifrada"
        }
    }

    fun togglePinNote(note: DecryptedNote) {
        viewModelScope.launch { vaultRepo.togglePinNote(note) }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            vaultRepo.deleteNote(noteId)
            refreshStorageStats()
            _statusMessage.value = "Nota eliminada"
        }
    }

    fun syncAppsState() {
        viewModelScope.launch {
            val (report, statusMap) = vaultRepo.syncSystemHiddenStates()
            _devicePrivacyReport.value = report
            _verificationMap.value = statusMap
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = vaultRepo.getInstalledLaunchableApps()
        }
    }

    fun saveInstalledApp(
        packageName: String,
        displayName: String,
        requestSystemHide: Boolean,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val verification = vaultRepo.saveInstalledApp(
                packageName = packageName,
                displayName = displayName,
                folderId = _selectedFolderId.value,
                requestSystemHide = requestSystemHide
            )
            val savedId = vaultRepo.getPrivateAppByPackageName(packageName)?.id ?: -1L
            val (report, statusMap) = vaultRepo.syncSystemHiddenStates()
            _devicePrivacyReport.value = report
            _verificationMap.value = statusMap
            _installedApps.value = vaultRepo.getInstalledLaunchableApps()
            _statusMessage.value = when (verification.status) {
                AppProtectionStatus.PROTEGIDA ->
                    "\"$displayName\" oculta del inicio y verificada como PROTEGIDA"
                AppProtectionStatus.AGREGADA ->
                    "\"$displayName\" registrada en Calculator (AGREGADA; sigue visible en el inicio)"
                AppProtectionStatus.NO_OCULTA ->
                    "\"$displayName\" sigue apareciendo en el inicio de Android (NO OCULTA)"
                AppProtectionStatus.NO_COMPATIBLE ->
                    "El dispositivo no permite ocultar \"$displayName\" desde esta app (NO COMPATIBLE; sigue en el inicio)"
            }
            if (savedId > 0L) onSaved(savedId)
        }
    }

    fun verifySingleApp(app: PrivateAppEntity) {
        viewModelScope.launch {
            val verification = vaultRepo.verifySingleApp(app)
            _verificationMap.update { it + (app.id to verification) }
            _devicePrivacyReport.value = vaultRepo.appHideManager.getDevicePrivacyReport()
            _statusMessage.value = "${app.displayName}: ${verification.status.label} — ${verification.reason}"
        }
    }

    fun updateAppHideMode(app: PrivateAppEntity, requestSystemHide: Boolean) {
        viewModelScope.launch {
            val verification = vaultRepo.updateAppHideMode(app, requestSystemHide)
            _verificationMap.update { it + (app.id to verification) }
            _devicePrivacyReport.value = vaultRepo.appHideManager.getDevicePrivacyReport()
            _statusMessage.value = "${app.displayName}: ${verification.status.label}"
        }
    }

    fun saveWebApp(displayName: String, url: String, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = vaultRepo.saveWebApp(displayName, url, _selectedFolderId.value)
            val (report, statusMap) = vaultRepo.syncSystemHiddenStates()
            _devicePrivacyReport.value = report
            _verificationMap.value = statusMap
            _statusMessage.value = "Web App aislada guardada (PROTEGIDA dentro de la bóveda)"
            if (savedId > 0L) onSaved(savedId)
        }
    }

    fun customizePrivateApp(
        appId: Long,
        displayName: String,
        customIconKey: String,
        isPasswordLocked: Boolean,
        newPassword: String?,
        clearCustomPassword: Boolean,
        onComplete: (PrivateAppEntity?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val updated = vaultRepo.customizePrivateApp(
                appId = appId,
                displayName = displayName,
                customIconKey = customIconKey,
                isPasswordLocked = isPasswordLocked,
                newPassword = newPassword,
                clearCustomPassword = clearCustomPassword
            )
            onComplete(updated)
        }
    }

    fun verifyPrivateAppPassword(app: PrivateAppEntity, candidatePassword: String): Boolean {
        return vaultRepo.verifyPrivateAppPassword(app, candidatePassword)
    }

    suspend fun getPrivateAppById(appId: Long): PrivateAppEntity? {
        return vaultRepo.getPrivateAppById(appId)
    }

    fun launchInstalledPrivateApp(app: PrivateAppEntity): Boolean {
        val launched = vaultRepo.appHideManager.launchPrivateApp(app.packageName)
        if (!launched) {
            _statusMessage.value = "No se pudo abrir ${app.displayName}"
        }
        return launched
    }

    fun openAndroidSecuritySettings() {
        val ok = vaultRepo.appHideManager.openAndroidSecuritySettings()
        if (!ok) {
            _statusMessage.value = "Abre Ajustes → Seguridad y privacidad en tu teléfono"
        }
    }

    fun openSamsungSecureFolderOrSettings() {
        val ok = vaultRepo.appHideManager.openSamsungSecureFolderOrSettings()
        if (!ok) {
            _statusMessage.value = "Abre Ajustes → Seguridad y privacidad → Carpeta Segura en tu Samsung"
        }
    }

    fun deletePrivateApp(app: PrivateAppEntity) {
        viewModelScope.launch {
            val status = vaultRepo.deletePrivateApp(app)
            val (report, statusMap) = vaultRepo.syncSystemHiddenStates()
            _devicePrivacyReport.value = report
            _verificationMap.value = statusMap
            _statusMessage.value = if (status == HideOperationStatus.UNHIDDEN_IN_SYSTEM) {
                "\"${app.displayName}\" restaurada en el inicio de Android y quitada de la bóveda"
            } else {
                "\"${app.displayName}\" quitada del registro de la bóveda"
            }
        }
    }

    // --- Audio Player Engine ---
    fun playTrack(track: VaultItemEntity) {
        viewModelScope.launch {
            runCatching {
                stopAudioPlayback()
                val tempFile = vaultRepo.decryptToTempFile(track)
                activeTempAudioFile = tempFile
                val player = MediaPlayer().apply {
                    setDataSource(tempFile.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        if (_audioState.value.isRepeat) {
                            seekTo(0)
                            start()
                        } else {
                            playNextTrack()
                        }
                    }
                    start()
                }
                mediaPlayer = player
                _audioState.update {
                    it.copy(
                        currentTrack = track,
                        isPlaying = true,
                        positionMs = 0,
                        durationMs = player.duration.coerceAtLeast(1)
                    )
                }
                startProgressLoop()
            }.onFailure {
                _statusMessage.value = "No se pudo reproducir el audio"
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            _audioState.update { it.copy(isPlaying = false) }
        } else {
            player.start()
            _audioState.update { it.copy(isPlaying = true) }
            startProgressLoop()
        }
    }

    fun seekTo(ms: Int) {
        mediaPlayer?.seekTo(ms)
        _audioState.update { it.copy(positionMs = ms) }
    }

    fun toggleShuffle() {
        _audioState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun toggleRepeat() {
        _audioState.update { it.copy(isRepeat = !it.isRepeat) }
    }

    fun playNextTrack() {
        val list = audioItems.value
        if (list.isEmpty()) return
        val current = _audioState.value.currentTrack
        val next = if (_audioState.value.isShuffle && list.size > 1) {
            list.filter { it.id != current?.id }.random()
        } else {
            val idx = list.indexOfFirst { it.id == current?.id }
            list[(idx + 1) % list.size]
        }
        playTrack(next)
    }

    fun playPreviousTrack() {
        val list = audioItems.value
        if (list.isEmpty()) return
        val current = _audioState.value.currentTrack
        val idx = list.indexOfFirst { it.id == current?.id }
        val prevIdx = if (idx <= 0) list.lastIndex else idx - 1
        playTrack(list[prevIdx])
    }

    fun stopAudioPlayback() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        activeTempAudioFile?.let { if (it.exists()) it.delete() }
        activeTempAudioFile = null
        _audioState.update { it.copy(currentTrack = null, isPlaying = false, positionMs = 0, durationMs = 0) }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _audioState.update { it.copy(positionMs = player.currentPosition) }
                }
                delay(400)
            }
        }
    }

    // --- Storage, Cache, Backup & Preferences ---
    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = vaultRepo.computeStorageStats()
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            vaultRepo.clearTempCache()
            refreshStorageStats()
            _statusMessage.value = "Caché temporal limpiada"
        }
    }

    fun exportEncryptedBackup(destUri: Uri, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                vaultRepo.exportEncryptedBackup(destUri, password)
                _statusMessage.value = "Copia de seguridad cifrada creada"
            }.onFailure {
                _statusMessage.value = "Error en copia: ${it.message}"
            }
            _isBusy.value = false
        }
    }

    fun restoreEncryptedBackup(sourceUri: Uri, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching {
                val count = vaultRepo.restoreEncryptedBackup(sourceUri, password)
                refreshStorageStats()
                _statusMessage.value = "$count elemento(s) restaurado(s)"
            }.onFailure {
                _statusMessage.value = "No se pudo restaurar: contraseña incorrecta o archivo inválido"
            }
            _isBusy.value = false
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { prefsRepo.setAccentPalette(palette) }
    }

    fun setCalculatorStyle(style: CalculatorStyle) {
        viewModelScope.launch { prefsRepo.setCalculatorStyle(style) }
    }

    fun setBackgroundStyle(style: BackgroundStyle) {
        viewModelScope.launch { prefsRepo.setBackgroundStyle(style) }
    }

    fun setVaultIconStyle(style: VaultIconStyle) {
        viewModelScope.launch { prefsRepo.setVaultIconStyle(style) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFlagSecureEnabled(enabled) }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoLockOnBackground(enabled) }
    }

    fun setHideVaultIcon(hidden: Boolean) {
        viewModelScope.launch { prefsRepo.setHideVaultIcon(hidden) }
    }

    fun setLauncherIconConfig(presetName: String, customLabel: String) {
        viewModelScope.launch { prefsRepo.setLauncherIconConfig(presetName, customLabel) }
    }

    fun setAppLaunchLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAppLaunchLockEnabled(enabled) }
    }

    fun setInactivityTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.setInactivityTimeoutSeconds(seconds) }
    }

    override fun onCleared() {
        super.onCleared()
        stopAudioPlayback()
        viewModelScope.launch(Dispatchers.IO) {
            vaultRepo.clearTempCache()
        }
    }
}
