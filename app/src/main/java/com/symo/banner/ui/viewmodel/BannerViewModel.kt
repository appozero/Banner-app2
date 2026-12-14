package com.symo.banner.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.symo.banner.data.AppDatabase
import com.symo.banner.data.entity.BannerProjectEntity
import com.symo.banner.data.entity.CropPresetEntity
import com.symo.banner.data.model.BannerTextPosition
import com.symo.banner.data.model.CropSettings
import com.symo.banner.data.model.ExportFormat
import com.symo.banner.data.model.PerImageTextPosition
import com.symo.banner.data.model.TextOverlayConfig
import com.symo.banner.data.model.TextOverlayMode
import com.symo.banner.data.repository.BannerRepository
import com.symo.banner.util.BannerComposerEngine
import com.symo.banner.util.ExportHelper
import com.symo.banner.util.ImageProcessingUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val TAG = "BannerViewModel"
private const val PREVIEW_SPACING_MULTIPLIER = 2
private const val EXPORT_SPACING_MULTIPLIER = 3

sealed class ScreenDestination {
    data object Home : ScreenDestination()
    data object CropSettings : ScreenDestination()
    data object BannerStudio : ScreenDestination()
}

data class BannerUiState(
    val currentScreen: ScreenDestination = ScreenDestination.Home,
    val selectedImagePaths: List<String> = emptyList(),
    val cropSettings: CropSettings = CropSettings.DEFAULT,
    val baseCropSettings: CropSettings = CropSettings.DEFAULT,
    val perImageCropSettings: Map<String, CropSettings> = emptyMap(),
    val editingImageIndex: Int? = null, // null = All images, 0..N-1 = Specific image
    val previewImageIndex: Int = 0,     // Currently displayed image in CropSettingsScreen (0..N-1)
    val columns: Int = 2,
    val spacingDp: Int = 12,
    val outerMarginDp: Int = 16,
    val backgroundColorHex: String = "#FFFFFF",
    val centerLastRow: Boolean = true,
    val showPreviewIndices: Boolean = true,
    val textOverlayConfig: TextOverlayConfig = TextOverlayConfig(),
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val jpgQuality: Int = 92,
    val isProcessing: Boolean = false,
    val isExporting: Boolean = false,
    val previewBannerBitmap: Bitmap? = null,
    val previewLayoutGeometry: BannerComposerEngine.BannerLayoutGeometry? = null,
    val sampleImageForCrop: Bitmap? = null,
    val sampleImageCroppedPreview: Bitmap? = null,
    val snackbarMessage: String? = null,
    val currentProjectName: String = "بنر المتجر",
    val loadedProjectId: Long? = null
) {
    val previewSpacingPx: Int
        get() = spacingDp * PREVIEW_SPACING_MULTIPLIER

    val previewOuterMarginPx: Int
        get() = outerMarginDp * PREVIEW_SPACING_MULTIPLIER
}

class BannerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BannerRepository
    val projects: StateFlow<List<BannerProjectEntity>>
    val presets: StateFlow<List<CropPresetEntity>>

    private val _uiState = MutableStateFlow(BannerUiState())
    val uiState: StateFlow<BannerUiState> = _uiState.asStateFlow()

    private var previewDebounceJob: Job? = null

    init {
        val db = AppDatabase.getDatabase(application)
        repository = BannerRepository(db, application)
        projects = repository.allProjects.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        presets = repository.allPresets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Load default preset on startup
        viewModelScope.launch {
            val defaultCrop = repository.getDefaultCropSettings()
            _uiState.update {
                it.copy(
                    cropSettings = defaultCrop,
                    baseCropSettings = defaultCrop
                )
            }
        }
    }

    fun navigateTo(screen: ScreenDestination) {
        _uiState.update { it.copy(currentScreen = screen) }
        if (screen == ScreenDestination.BannerStudio) {
            refreshBannerPreview()
        }
    }

    /**
     * Called when user taps a specific image in the Banner Studio preview or image strip
     * to return to the Crop screen and edit ONLY that image's crop settings.
     */
    fun openCropForImage(index: Int) {
        val state = _uiState.value
        if (index !in state.selectedImagePaths.indices) return

        viewModelScope.launch(Dispatchers.Default) {
            val targetPath = state.selectedImagePaths[index]
            val targetCrop = state.perImageCropSettings[targetPath] ?: state.baseCropSettings
            val sampleBitmap = ImageProcessingUtils.decodeSampledBitmap(targetPath, 800)
            val sampleCropped = sampleBitmap?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, targetCrop)
            }

            _uiState.update {
                it.copy(
                    editingImageIndex = index,
                    previewImageIndex = index,
                    cropSettings = targetCrop,
                    sampleImageForCrop = sampleBitmap,
                    sampleImageCroppedPreview = sampleCropped,
                    currentScreen = ScreenDestination.CropSettings,
                    snackbarMessage = "تعديل قص الصورة رقم ${index + 1} منفردة"
                )
            }
        }
    }

    /**
     * Switches between editing all images (index == null) or a single image (index in 0..N-1)
     * inside CropSettingsScreen.
     */
    fun selectCropTarget(index: Int?) {
        val state = _uiState.value
        if (state.selectedImagePaths.isEmpty()) return

        viewModelScope.launch(Dispatchers.Default) {
            val targetPreviewIdx = index ?: state.previewImageIndex.coerceIn(state.selectedImagePaths.indices)
            val previewPath = state.selectedImagePaths[targetPreviewIdx]

            val activeCrop = if (index != null && index in state.selectedImagePaths.indices) {
                state.perImageCropSettings[previewPath] ?: state.baseCropSettings
            } else {
                state.perImageCropSettings[previewPath] ?: state.baseCropSettings
            }

            val sampleBitmap = ImageProcessingUtils.decodeSampledBitmap(previewPath, 800)
            val sampleCropped = sampleBitmap?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, activeCrop)
            }

            _uiState.update {
                it.copy(
                    editingImageIndex = index,
                    previewImageIndex = targetPreviewIdx,
                    cropSettings = if (index != null) activeCrop else state.baseCropSettings,
                    sampleImageForCrop = sampleBitmap,
                    sampleImageCroppedPreview = sampleCropped
                )
            }
        }
    }

    /**
     * Swipes or steps to a specific image index inside the CropSettingsScreen preview area.
     */
    fun setPreviewImageIndex(newIndex: Int) {
        val state = _uiState.value
        if (newIndex !in state.selectedImagePaths.indices || newIndex == state.previewImageIndex) return

        viewModelScope.launch(Dispatchers.Default) {
            val previewPath = state.selectedImagePaths[newIndex]
            val newEditingIdx = if (state.editingImageIndex != null) newIndex else null
            val activeCrop = if (newEditingIdx != null) {
                state.perImageCropSettings[previewPath] ?: state.baseCropSettings
            } else {
                state.perImageCropSettings[previewPath] ?: state.baseCropSettings
            }

            val sampleBitmap = ImageProcessingUtils.decodeSampledBitmap(previewPath, 800)
            val sampleCropped = sampleBitmap?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, activeCrop)
            }

            _uiState.update {
                it.copy(
                    previewImageIndex = newIndex,
                    editingImageIndex = newEditingIdx,
                    cropSettings = if (newEditingIdx != null) activeCrop else state.baseCropSettings,
                    sampleImageForCrop = sampleBitmap,
                    sampleImageCroppedPreview = sampleCropped
                )
            }
        }
    }

    /**
     * Applies the currently active crop settings to ALL images in the project.
     */
    fun applyCurrentCropToAllImages() {
        _uiState.update { current ->
            val updatedSample = current.sampleImageForCrop?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, current.cropSettings)
            }
            current.copy(
                baseCropSettings = current.cropSettings,
                perImageCropSettings = emptyMap(),
                editingImageIndex = null,
                sampleImageCroppedPreview = updatedSample,
                snackbarMessage = "تم تعميم إعدادات القص الحالية على جميع الصور!"
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun onStoragePermissionDenied(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun importSelectedImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val context = getApplication<Application>()
            val paths = mutableListOf<String>()

            for (uri in uris) {
                try {
                    val savedPath = ImageProcessingUtils.persistImageUri(context, uri)
                    paths.add(savedPath)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to persist image URI: $uri", e)
                }
            }

            if (paths.isNotEmpty()) {
                val defaultCrop = _uiState.value.baseCropSettings
                val sampleBitmap = ImageProcessingUtils.decodeSampledBitmap(paths.first(), 800)
                val sampleCropped = sampleBitmap?.let {
                    ImageProcessingUtils.cropBitmapInPlace(it, defaultCrop)
                }

                _uiState.update {
                    it.copy(
                        selectedImagePaths = paths,
                        cropSettings = defaultCrop,
                        perImageCropSettings = emptyMap(),
                        textOverlayConfig = TextOverlayConfig(),
                        editingImageIndex = null,
                        previewImageIndex = 0,
                        sampleImageForCrop = sampleBitmap,
                        sampleImageCroppedPreview = sampleCropped,
                        isProcessing = false,
                        currentScreen = ScreenDestination.CropSettings,
                        loadedProjectId = null,
                        currentProjectName = "بنر ${paths.size} صور"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        snackbarMessage = "تعذر تحميل الصور المختارة"
                    )
                }
            }
        }
    }

    fun appendImageAndOpenSingleCrop(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val context = getApplication<Application>()
            val savedPath = try {
                ImageProcessingUtils.persistImageUri(context, uri)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist appended image URI: $uri", e)
                null
            }

            if (savedPath != null) {
                val baseCrop = _uiState.value.baseCropSettings
                val sampleBitmap = ImageProcessingUtils.decodeSampledBitmap(savedPath, 800)
                val sampleCropped = sampleBitmap?.let {
                    ImageProcessingUtils.cropBitmapInPlace(it, baseCrop)
                }

                _uiState.update { current ->
                    val updatedPaths = current.selectedImagePaths + savedPath
                    val newIndex = updatedPaths.lastIndex
                    current.copy(
                        selectedImagePaths = updatedPaths,
                        editingImageIndex = newIndex,
                        previewImageIndex = newIndex,
                        cropSettings = baseCrop,
                        sampleImageForCrop = sampleBitmap,
                        sampleImageCroppedPreview = sampleCropped,
                        isProcessing = false,
                        currentScreen = ScreenDestination.CropSettings,
                        snackbarMessage = "تمت إضافة الصورة رقم ${newIndex + 1} — في وضع القص المنفرد"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        snackbarMessage = "تعذر إضافة الصورة المختارة"
                    )
                }
            }
        }
    }

    fun updateCropSettings(cropSettings: CropSettings) {
        _uiState.update { current ->
            val updatedSample = current.sampleImageForCrop?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, cropSettings)
            }
            val editIdx = current.editingImageIndex
            if (editIdx != null && editIdx in current.selectedImagePaths.indices) {
                val targetPath = current.selectedImagePaths[editIdx]
                val updatedMap = current.perImageCropSettings.toMutableMap().apply {
                    put(targetPath, cropSettings)
                }
                current.copy(
                    cropSettings = cropSettings,
                    perImageCropSettings = updatedMap,
                    sampleImageCroppedPreview = updatedSample
                )
            } else {
                current.copy(
                    cropSettings = cropSettings,
                    baseCropSettings = cropSettings,
                    sampleImageCroppedPreview = updatedSample
                )
            }
        }
    }

    fun saveCropSettingsAsDefault() {
        viewModelScope.launch {
            repository.saveDefaultCropSettings(_uiState.value.cropSettings)
            _uiState.update { it.copy(snackbarMessage = "تم حفظ إعدادات القص كافتراضي لجميع الصور الجديدة!") }
        }
    }

    fun saveNamedCropPreset(name: String, setAsDefault: Boolean = false) {
        viewModelScope.launch {
            val validName = name.ifBlank { "إعداد قص مخصص" }
            repository.saveNamedCropPreset(
                name = validName,
                cropSettings = _uiState.value.cropSettings,
                setAsDefault = setAsDefault
            )
            _uiState.update { it.copy(snackbarMessage = "تم حفظ نموذج القص: \"$validName\" بنجاح!") }
        }
    }

    fun deleteCropPreset(preset: CropPresetEntity) {
        viewModelScope.launch {
            repository.deletePreset(preset)
            _uiState.update { it.copy(snackbarMessage = "تم حذف نموذج القص: \"${preset.name}\"") }
        }
    }

    fun setColumns(cols: Int) {
        _uiState.update { it.copy(columns = cols.coerceIn(1, 5)) }
        schedulePreviewRefresh()
    }

    fun setSpacing(spacingDp: Int) {
        _uiState.update { it.copy(spacingDp = spacingDp.coerceIn(0, 80)) }
        schedulePreviewRefresh()
    }

    fun setOuterMargin(marginDp: Int) {
        _uiState.update { it.copy(outerMarginDp = marginDp.coerceIn(0, 80)) }
        schedulePreviewRefresh()
    }

    fun setBackgroundColor(colorHex: String) {
        _uiState.update { it.copy(backgroundColorHex = colorHex) }
        schedulePreviewRefresh()
    }

    fun setCenterLastRow(enabled: Boolean) {
        _uiState.update { it.copy(centerLastRow = enabled) }
        refreshBannerPreview()
    }

    fun setShowPreviewIndices(enabled: Boolean) {
        _uiState.update { it.copy(showPreviewIndices = enabled) }
    }

    fun setTextOverlayMode(mode: TextOverlayMode) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(mode = mode))
        }
        refreshBannerPreview()
    }

    fun setUnifiedBannerText(text: String) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(unifiedText = text))
        }
        schedulePreviewRefresh()
    }

    fun setBannerTextPosition(position: BannerTextPosition) {
        val safePosition = if (position == BannerTextPosition.TOP_CORNER) {
            BannerTextPosition.BOTTOM_FOOTER
        } else {
            position
        }
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(bannerPosition = safePosition))
        }
        refreshBannerPreview()
    }

    fun setPerImageTextPosition(position: PerImageTextPosition) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(perImagePosition = position))
        }
        refreshBannerPreview()
    }

    fun setPerImageBadgePosition(posX: Float, posY: Float) {
        _uiState.update {
            it.copy(
                textOverlayConfig = it.textOverlayConfig.copy(
                    badgePosX = posX.coerceIn(0f, 1f),
                    badgePosY = posY.coerceIn(0f, 1f)
                )
            )
        }
        refreshBannerPreview()
    }

    fun setTextBadgeColorHex(hex: String) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(badgeColorHex = hex))
        }
        refreshBannerPreview()
    }

    fun setTextFontScale(scale: Float) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(fontScale = scale.coerceIn(0.6f, 2.2f)))
        }
        schedulePreviewRefresh()
    }

    fun setTextBold(isBold: Boolean) {
        _uiState.update {
            it.copy(textOverlayConfig = it.textOverlayConfig.copy(isBold = isBold))
        }
        refreshBannerPreview()
    }

    fun setPerImageText(path: String, text: String) {
        _uiState.update { state ->
            val updatedTexts = state.textOverlayConfig.perImageTexts.toMutableMap().apply {
                if (text.isEmpty()) remove(path) else put(path, text)
            }
            val nextMode = if (text.isNotBlank() && state.textOverlayConfig.mode != TextOverlayMode.PER_IMAGE) {
                TextOverlayMode.PER_IMAGE
            } else {
                state.textOverlayConfig.mode
            }
            state.copy(
                textOverlayConfig = state.textOverlayConfig.copy(
                    mode = nextMode,
                    perImageTexts = updatedTexts
                )
            )
        }
        schedulePreviewRefresh()
    }

    fun clearAllPerImageTexts() {
        _uiState.update { state ->
            state.copy(
                textOverlayConfig = state.textOverlayConfig.copy(perImageTexts = emptyMap())
            )
        }
        refreshBannerPreview()
    }

    fun setExportFormat(format: ExportFormat) {
        _uiState.update { it.copy(exportFormat = format) }
    }

    fun setJpgQuality(quality: Int) {
        _uiState.update { it.copy(jpgQuality = quality.coerceIn(40, 100)) }
    }

    fun setProjectName(name: String) {
        _uiState.update { it.copy(currentProjectName = name) }
    }

    fun moveImage(fromIndex: Int, toIndex: Int) {
        val currentList = _uiState.value.selectedImagePaths.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices && fromIndex != toIndex) {
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            _uiState.update {
                it.copy(
                    selectedImagePaths = currentList,
                    snackbarMessage = "تم نقل الصورة إلى الموضع ${toIndex + 1}"
                )
            }
            refreshBannerPreview()
        }
    }

    fun removeImage(index: Int) {
        val currentList = _uiState.value.selectedImagePaths.toMutableList()
        if (index in currentList.indices) {
            val removedPath = currentList.removeAt(index)
            val updatedPerImageMap = _uiState.value.perImageCropSettings.toMutableMap().apply {
                remove(removedPath)
            }
            val updatedTextsMap = _uiState.value.textOverlayConfig.perImageTexts.toMutableMap().apply {
                if (!currentList.contains(removedPath)) {
                    remove(removedPath)
                }
            }
            _uiState.update {
                it.copy(
                    selectedImagePaths = currentList,
                    perImageCropSettings = updatedPerImageMap,
                    textOverlayConfig = it.textOverlayConfig.copy(perImageTexts = updatedTextsMap),
                    editingImageIndex = null,
                    previewImageIndex = it.previewImageIndex.coerceAtMost((currentList.size - 1).coerceAtLeast(0))
                )
            }
            viewModelScope.launch {
                if (!currentList.contains(removedPath) && !repository.isImagePathInUse(removedPath)) {
                    ImageProcessingUtils.deleteFile(removedPath)
                }
            }
            if (currentList.isEmpty()) {
                _uiState.update { it.copy(currentScreen = ScreenDestination.Home) }
            } else {
                refreshBannerPreview()
            }
        }
    }

    private fun schedulePreviewRefresh() {
        previewDebounceJob?.cancel()
        previewDebounceJob = viewModelScope.launch {
            delay(140) // debounce for smooth slider & typing changes
            refreshBannerPreview()
        }
    }

    private suspend fun renderFullResolutionBanner(state: BannerUiState): Bitmap? {
        val parsedColor = ImageProcessingUtils.parseColorSafe(state.backgroundColorHex)
        val config = BannerComposerEngine.CompositionConfig(
            columns = state.columns,
            spacingPx = state.spacingDp * EXPORT_SPACING_MULTIPLIER,
            outerMarginPx = state.outerMarginDp * EXPORT_SPACING_MULTIPLIER,
            backgroundColor = parsedColor,
            isPreview = false, // Full high-resolution export (NO preview index badges)
            centerLastRow = state.centerLastRow,
            textOverlayConfig = state.textOverlayConfig
        )
        return BannerComposerEngine.createBanner(
            imagePaths = state.selectedImagePaths,
            cropSettings = state.baseCropSettings,
            config = config,
            perImageCropSettings = state.perImageCropSettings
        )
    }

    fun refreshBannerPreview() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.selectedImagePaths.isEmpty()) return@launch

            _uiState.update { it.copy(isProcessing = true) }

            val parsedColor = ImageProcessingUtils.parseColorSafe(state.backgroundColorHex)

            val config = BannerComposerEngine.CompositionConfig(
                columns = state.columns,
                spacingPx = state.previewSpacingPx,
                outerMarginPx = state.previewOuterMarginPx,
                backgroundColor = parsedColor,
                isPreview = true,
                maxCanvasWidth = 1400,
                centerLastRow = state.centerLastRow,
                textOverlayConfig = state.textOverlayConfig
            )

            val result = BannerComposerEngine.createBannerWithGeometry(
                imagePaths = state.selectedImagePaths,
                cropSettings = state.baseCropSettings,
                config = config,
                perImageCropSettings = state.perImageCropSettings
            )

            _uiState.update {
                it.copy(
                    previewBannerBitmap = result?.bitmap,
                    previewLayoutGeometry = result?.geometry,
                    isProcessing = false
                )
            }
        }
    }

    fun saveCurrentProject(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.selectedImagePaths.isEmpty()) return@launch

            val projId = repository.saveProject(
                name = state.currentProjectName.ifBlank { "مشروع بنر" },
                imagePaths = state.selectedImagePaths,
                cropSettings = state.baseCropSettings,
                perImageCropSettings = state.perImageCropSettings,
                columns = state.columns,
                spacingDp = state.spacingDp,
                outerMarginDp = state.outerMarginDp,
                backgroundColorHex = state.backgroundColorHex,
                exportFormat = state.exportFormat.name,
                jpgQuality = state.jpgQuality,
                centerLastRow = state.centerLastRow,
                textOverlayConfig = state.textOverlayConfig,
                thumbnailBitmap = state.previewBannerBitmap
            )

            _uiState.update {
                it.copy(
                    loadedProjectId = projId,
                    snackbarMessage = "تم حفظ المشروع بنجاح!"
                )
            }
            onComplete()
        }
    }

    fun loadProject(project: BannerProjectEntity) {
        viewModelScope.launch {
            val rawEntries = project.imagePathsJson.split(",").filter { it.isNotBlank() }
            val paths = mutableListOf<String>()
            val perImageMap = mutableMapOf<String, CropSettings>()

            for (entry in rawEntries) {
                val trimmed = entry.trim()
                if (trimmed.contains("|")) {
                    val path = trimmed.substringBefore("|")
                    val cropStr = trimmed.substringAfter("|")
                    paths.add(path)
                    perImageMap[path] = CropSettings.fromString(cropStr)
                } else {
                    paths.add(trimmed)
                }
            }

            val baseCrop = CropSettings(
                topPercent = project.cropTop,
                bottomPercent = project.cropBottom,
                leftPercent = project.cropLeft,
                rightPercent = project.cropRight
            )

            val firstEffectiveCrop = paths.firstOrNull()?.let { perImageMap[it] } ?: baseCrop

            val sampleBitmap = if (paths.isNotEmpty()) {
                ImageProcessingUtils.decodeSampledBitmap(paths.first(), 800)
            } else null

            val sampleCropped = sampleBitmap?.let {
                ImageProcessingUtils.cropBitmapInPlace(it, firstEffectiveCrop)
            }

            val format = try {
                ExportFormat.valueOf(project.exportFormat)
            } catch (e: Exception) {
                ExportFormat.PNG
            }

            val parsedTexts = mutableMapOf<String, String>()
            if (project.perImageTextsJson.isNotBlank()) {
                try {
                    val jsonObj = JSONObject(project.perImageTextsJson)
                    val keys = jsonObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        parsedTexts[key] = jsonObj.optString(key, "")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to parse perImageTextsJson", e)
                }
            }

            val parsedBannerPos = runCatching { BannerTextPosition.valueOf(project.bannerTextPosition) }
                .getOrDefault(BannerTextPosition.BOTTOM_FOOTER)
            val safeBannerPos = if (parsedBannerPos == BannerTextPosition.TOP_CORNER) {
                BannerTextPosition.BOTTOM_FOOTER
            } else {
                parsedBannerPos
            }

            val restoredTextConfig = TextOverlayConfig(
                mode = runCatching { TextOverlayMode.valueOf(project.textOverlayMode) }.getOrDefault(TextOverlayMode.NONE),
                unifiedText = project.unifiedText,
                bannerPosition = safeBannerPos,
                perImagePosition = runCatching { PerImageTextPosition.valueOf(project.perImageTextPosition) }.getOrDefault(PerImageTextPosition.BOTTOM_STRIP),
                badgeColorHex = project.textBadgeColorHex.ifBlank { "#18181B" },
                fontScale = project.textScale.coerceIn(0.6f, 2.2f),
                isBold = project.isTextBold,
                badgePosX = project.badgePosX.coerceIn(0f, 1f),
                badgePosY = project.badgePosY.coerceIn(0f, 1f),
                perImageTexts = parsedTexts
            )

            _uiState.update {
                it.copy(
                    currentScreen = ScreenDestination.BannerStudio,
                    selectedImagePaths = paths,
                    cropSettings = firstEffectiveCrop,
                    baseCropSettings = baseCrop,
                    perImageCropSettings = perImageMap,
                    editingImageIndex = null,
                    previewImageIndex = 0,
                    columns = project.columns,
                    spacingDp = project.spacingDp,
                    outerMarginDp = project.outerMarginDp,
                    backgroundColorHex = project.backgroundColorHex,
                    centerLastRow = project.centerLastRow,
                    textOverlayConfig = restoredTextConfig,
                    exportFormat = format,
                    jpgQuality = project.jpgQuality,
                    currentProjectName = project.name,
                    loadedProjectId = project.id,
                    sampleImageForCrop = sampleBitmap,
                    sampleImageCroppedPreview = sampleCropped
                )
            }
            refreshBannerPreview()
        }
    }

    fun deleteProject(project: BannerProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            _uiState.update { it.copy(snackbarMessage = "تم حذف المشروع") }
        }
    }

    suspend fun exportBannerToGallery(context: Context): Uri? = withContext(Dispatchers.Default) {
        val state = _uiState.value
        _uiState.update { it.copy(isExporting = true) }

        val fullResBitmap = renderFullResolutionBanner(state)

        val savedUri = if (fullResBitmap != null) {
            ExportHelper.saveBitmapToGallery(
                context = context,
                bitmap = fullResBitmap,
                format = state.exportFormat,
                quality = state.jpgQuality,
                baseName = state.currentProjectName.replace("\\s+".toRegex(), "_")
            )
        } else null

        fullResBitmap?.recycle()
        _uiState.update {
            it.copy(
                isExporting = false,
                snackbarMessage = if (savedUri != null) "تم حفظ البنر بدقة عالية في المعرض بنجاح!" else "حدث خطأ أثناء حفظ البنر"
            )
        }
        savedUri
    }

    suspend fun createShareIntent(context: Context): Intent? = withContext(Dispatchers.Default) {
        val state = _uiState.value
        _uiState.update { it.copy(isExporting = true) }

        val fullResBitmap = renderFullResolutionBanner(state)

        val shareIntent = if (fullResBitmap != null) {
            ExportHelper.prepareShareIntent(
                context = context,
                bitmap = fullResBitmap,
                format = state.exportFormat,
                quality = state.jpgQuality
            )
        } else null

        fullResBitmap?.recycle()
        _uiState.update { it.copy(isExporting = false) }
        shareIntent
    }

    fun resetToHome() {
        _uiState.update {
            it.copy(
                currentScreen = ScreenDestination.Home,
                selectedImagePaths = emptyList(),
                perImageCropSettings = emptyMap(),
                textOverlayConfig = TextOverlayConfig(),
                editingImageIndex = null,
                previewImageIndex = 0,
                previewBannerBitmap = null,
                previewLayoutGeometry = null,
                sampleImageForCrop = null,
                sampleImageCroppedPreview = null,
                loadedProjectId = null
            )
        }
    }
}
