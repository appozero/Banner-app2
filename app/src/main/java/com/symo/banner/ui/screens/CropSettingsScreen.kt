package com.symo.banner.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Filter1
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.symo.banner.R
import com.symo.banner.data.entity.CropPresetEntity
import com.symo.banner.data.model.CropSettings
import com.symo.banner.ui.components.CropOverlayView
import com.symo.banner.ui.theme.AccentAmberDark
import com.symo.banner.ui.theme.BorderField
import com.symo.banner.ui.theme.BorderLight
import com.symo.banner.ui.theme.BorderMedium
import com.symo.banner.ui.theme.BorderSubtle
import com.symo.banner.ui.theme.PrimaryIndigoSelected
import com.symo.banner.ui.theme.PureWhite
import com.symo.banner.ui.theme.SurfaceSubtle
import com.symo.banner.ui.theme.TextBody
import com.symo.banner.ui.theme.TextDarkGray
import com.symo.banner.ui.theme.TextMuted
import com.symo.banner.ui.theme.TextSecondary
import com.symo.banner.ui.viewmodel.BannerUiState
import com.symo.banner.ui.viewmodel.BannerViewModel
import com.symo.banner.ui.viewmodel.ScreenDestination

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropSettingsScreen(
    viewModel: BannerViewModel,
    uiState: BannerUiState,
    modifier: Modifier = Modifier
) {
    var previewTab by remember { mutableIntStateOf(1) }
    val crop = uiState.cropSettings
    val editingIdx = uiState.editingImageIndex
    val previewIdx = uiState.previewImageIndex
    val totalImages = uiState.selectedImagePaths.size

    val savedPresets by viewModel.presets.collectAsStateWithLifecycle()
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetToDelete by remember { mutableStateOf<CropPresetEntity?>(null) }

    val latestPreviewIdx by rememberUpdatedState(previewIdx)
    val latestTotalImages by rememberUpdatedState(totalImages)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.crop_settings),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(ScreenDestination.Home) },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("crop_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { viewModel.saveCropSettingsAsDefault() },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = PrimaryIndigoSelected
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "حفظ كافتراضي",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Equal-Sized Secondary Button (weight 1f, height 48.dp)
                    OutlinedButton(
                        onClick = { showSavePresetDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_crop_preset_action"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderMedium),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "حفظ كنموذج",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextBody
                        )
                    }

                    // Equal-Sized Primary Button (weight 1f, height 48.dp)
                    Button(
                        onClick = { viewModel.navigateTo(ScreenDestination.BannerStudio) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("continue_to_banner_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = PureWhite
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (editingIdx != null) "حفظ والعودة للمعاينة" else "تجميع البنر",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Compact Single-Line Presets & Reset Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { viewModel.updateCropSettings(CropSettings(0f, 0f, 0f, 0f)) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "تصفير",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                item {
                    LuminousPresetChip(
                        label = "متجر عادي (12%-8%)",
                        isSelected = crop.topPercent == 12f && crop.bottomPercent == 8f && crop.leftPercent == 0f && crop.rightPercent == 0f,
                        onClick = { viewModel.updateCropSettings(CropSettings.DEFAULT) }
                    )
                }
                item {
                    LuminousPresetChip(
                        label = "مدمج (8%-5%)",
                        isSelected = crop.topPercent == 8f && crop.bottomPercent == 5f,
                        onClick = { viewModel.updateCropSettings(CropSettings.COMPACT) }
                    )
                }
                item {
                    LuminousPresetChip(
                        label = "هيدر عريض (16%-10%)",
                        isSelected = crop.topPercent == 16f && crop.bottomPercent == 10f,
                        onClick = { viewModel.updateCropSettings(CropSettings.DEEP_HEADER) }
                    )
                }

                items(savedPresets, key = { it.id }) { preset ->
                    val isSelected = crop.topPercent == preset.cropTop &&
                            crop.bottomPercent == preset.cropBottom &&
                            crop.leftPercent == preset.cropLeft &&
                            crop.rightPercent == preset.cropRight

                    LuminousCustomPresetChip(
                        preset = preset,
                        isSelected = isSelected,
                        onClick = {
                            viewModel.updateCropSettings(
                                CropSettings(
                                    topPercent = preset.cropTop,
                                    bottomPercent = preset.cropBottom,
                                    leftPercent = preset.cropLeft,
                                    rightPercent = preset.cropRight
                                )
                            )
                        },
                        onDelete = { presetToDelete = preset }
                    )
                }
            }

            // 2. Swipeable Preview Card (Takes weight(1f) so controls below never get pushed off-screen!)
            var dragAccumulator by remember { mutableFloatStateOf(0f) }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Integrated Compact Mode Switcher ("النتيجة المقصوصة" vs "حدود القص")
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (previewTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { previewTab = 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "النتيجة المقصوصة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (previewTab == 1) PureWhite else PrimaryIndigoSelected,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (previewTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { previewTab = 0 },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "حدود القص",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (previewTab == 0) PureWhite else PrimaryIndigoSelected,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Swipeable Image Canvas Area
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumulator = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumulator += dragAmount
                                    },
                                    onDragEnd = {
                                        val count = latestTotalImages
                                        val cur = latestPreviewIdx
                                        if (count > 1) {
                                            if (dragAccumulator > 50f) {
                                                val next = (cur + 1) % count
                                                viewModel.setPreviewImageIndex(next)
                                            } else if (dragAccumulator < -50f) {
                                                val prev = if (cur - 1 < 0) count - 1 else cur - 1
                                                viewModel.setPreviewImageIndex(prev)
                                            }
                                        }
                                        dragAccumulator = 0f
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = previewIdx,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "crop_image_swipe_preview",
                            modifier = Modifier.fillMaxSize()
                        ) { _ ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewTab == 0) {
                                    CropOverlayView(
                                        bitmap = uiState.sampleImageForCrop,
                                        cropSettings = crop,
                                        modifier = Modifier.fillMaxHeight()
                                    )
                                } else {
                                    if (uiState.sampleImageCroppedPreview != null) {
                                        val aspect = uiState.sampleImageCroppedPreview.width.toFloat() /
                                                uiState.sampleImageCroppedPreview.height.toFloat().coerceAtLeast(1f)
                                        Image(
                                            bitmap = uiState.sampleImageCroppedPreview.asImageBitmap(),
                                            contentDescription = "النتيجة المقصوصة",
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .aspectRatio(aspect)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                        )
                                    }
                                }
                            }
                        }

                        // Active Image Counter Badge in Top Start
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                        ) {
                            Text(
                                text = if (totalImages > 0) {
                                    "صورة ${previewIdx + 1} من $totalImages" + if (editingIdx != null) " (قص منفرد)" else ""
                                } else {
                                    "المعاينة"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        // Side Navigation Arrows & Bottom Dots when multiple images exist
                        if (totalImages > 1) {
                            Surface(
                                shape = CircleShape,
                                color = PureWhite.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 4.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val prev = if (previewIdx - 1 < 0) totalImages - 1 else previewIdx - 1
                                        viewModel.setPreviewImageIndex(prev)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "الصورة السابقة",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = PureWhite.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = (previewIdx + 1) % totalImages
                                        viewModel.setPreviewImageIndex(next)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "الصورة التالية",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PureWhite.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    (0 until totalImages.coerceAtMost(10)).forEach { idx ->
                                        val isCurrent = idx == previewIdx
                                        Box(
                                            modifier = Modifier
                                                .height(5.dp)
                                                .width(if (isCurrent) 14.dp else 5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isCurrent) MaterialTheme.colorScheme.primary else BorderMedium
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 2x2 Grid Crop Controls Relying Primarily on Large, Clear (-) and (+) Buttons!
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: Top and Bottom
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            LuminousCropControl(
                                title = "الأعلى (الهيدر)",
                                value = crop.topPercent,
                                max = 40f,
                                onValueChange = { viewModel.updateCropSettings(crop.copy(topPercent = it)) },
                                testTag = "slider_top_crop"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            LuminousCropControl(
                                title = "الأسفل (التنقل)",
                                value = crop.bottomPercent,
                                max = 40f,
                                onValueChange = { viewModel.updateCropSettings(crop.copy(bottomPercent = it)) },
                                testTag = "slider_bottom_crop"
                            )
                        }
                    }

                    // Row 2: Right and Left
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            LuminousCropControl(
                                title = "اليمين (حافة)",
                                value = crop.rightPercent,
                                max = 25f,
                                onValueChange = { viewModel.updateCropSettings(crop.copy(rightPercent = it)) },
                                testTag = "slider_right_crop"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            LuminousCropControl(
                                title = "اليسار (حافة)",
                                value = crop.leftPercent,
                                max = 25f,
                                onValueChange = { viewModel.updateCropSettings(crop.copy(leftPercent = it)) },
                                testTag = "slider_left_crop"
                            )
                        }
                    }
                }
            }
        }
    }

    // Save & Name Preset Dialog with Equal-Sized Buttons
    if (showSavePresetDialog) {
        var presetNameInput by remember { mutableStateOf("") }
        var setAsDefaultCheck by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        "حفظ وتسمية نموذج القص",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل اسماً مخصصاً لحفظ نسب القص الحالية (أعلى: ${crop.topPercent.toInt()}% • أسفل: ${crop.bottomPercent.toInt()}% • يمين: ${crop.rightPercent.toInt()}% • يسار: ${crop.leftPercent.toInt()}%):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        label = { Text("اسم النموذج (مثل: متجر أمازون، سلة، نون)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = BorderField,
                            focusedContainerColor = PureWhite,
                            unfocusedContainerColor = SurfaceSubtle,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { setAsDefaultCheck = !setAsDefaultCheck }
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Checkbox(
                            checked = setAsDefaultCheck,
                            onCheckedChange = { setAsDefaultCheck = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "تعيين كافتراضي للصور المستقبلية",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextBody
                        )
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSavePresetDialog = false },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderMedium),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            "إلغاء",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextBody
                        )
                    }
                    Button(
                        onClick = {
                            val name = presetNameInput.ifBlank { "نموذج ${crop.topPercent.toInt()}%-${crop.bottomPercent.toInt()}%" }
                            viewModel.saveNamedCropPreset(name, setAsDefault = setAsDefaultCheck)
                            showSavePresetDialog = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            "حفظ النموذج",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            },
            dismissButton = null
        )
    }

    // Delete Preset Confirmation Dialog with Equal-Sized Buttons
    presetToDelete?.let { preset ->
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    "حذف النموذج",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    "هل أنت متأكد من حذف النموذج \"${preset.name}\"؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDarkGray
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { presetToDelete = null },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderMedium),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            "إلغاء",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextBody
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.deleteCropPreset(preset)
                            presetToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            "حذف",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            },
            dismissButton = null
        )
    }
}

@Composable
private fun LuminousPresetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else BorderLight
        ),
        shadowElevation = if (isSelected) 1.dp else 0.dp,
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) PrimaryIndigoSelected else TextDarkGray
            )
        }
    }
}

@Composable
private fun LuminousCustomPresetChip(
    preset: CropPresetEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else BorderLight
        ),
        shadowElevation = if (isSelected) 1.dp else 0.dp,
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxHeight()
                .clickable { onClick() }
                .padding(start = 10.dp, end = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (preset.isDefault) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "افتراضي",
                    tint = AccentAmberDark,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isSelected) PrimaryIndigoSelected else TextBody
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "حذف النموذج",
                    tint = TextMuted,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun LuminousCropControl(
    title: String,
    value: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Row: Direction Label + Percentage Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextBody
                )
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${value.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                }
            }

            // Primary Control Row: Large Equal-Sized (+) on right and (-) on left (42.dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large +1% Button (Right in RTL)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onValueChange((value + 1f).coerceAtMost(max)) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "زيادة",
                            modifier = Modifier.size(20.dp),
                            tint = PureWhite
                        )
                    }
                }

                // Large -1% Button (Left in RTL)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, BorderMedium),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onValueChange((value - 1f).coerceAtLeast(0f)) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "إنقاص",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
