package com.symo.banner.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.symo.banner.R
import com.symo.banner.data.model.BannerTextPosition
import com.symo.banner.data.model.ExportFormat
import com.symo.banner.data.model.PerImageTextPosition
import com.symo.banner.data.model.TextOverlayMode
import com.symo.banner.ui.components.ReorderImageStrip
import com.symo.banner.ui.components.ZoomableBannerView
import com.symo.banner.ui.theme.BorderField
import com.symo.banner.ui.theme.BorderIndigoLight
import com.symo.banner.ui.theme.BorderLight
import com.symo.banner.ui.theme.BorderMedium
import com.symo.banner.ui.theme.ErrorRed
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
import com.symo.banner.util.ExportHelper
import com.symo.banner.util.ImageProcessingUtils
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BannerStudioScreen(
    viewModel: BannerViewModel,
    uiState: BannerUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showExportDialog by remember { mutableStateOf(false) }
    var showSaveProjectDialog by remember { mutableStateOf(false) }
    var showControlsPanel by remember { mutableStateOf(false) }
    var bottomSheetTab by remember { mutableIntStateOf(1) } // 1: Design (Spacing+Bg+Center), 2: Text, 3: Reorder
    var tappedImageIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = showControlsPanel) {
        showControlsPanel = false
    }

    val addImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.appendImageAndOpenSingleCrop(uri)
        }
    }

    val storagePermissionDeniedMsg = stringResource(R.string.storage_permission_denied)
    val writeStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            coroutineScope.launch {
                viewModel.exportBannerToGallery(context)
                showExportDialog = false
            }
        } else {
            showExportDialog = false
            viewModel.onStoragePermissionDenied(storagePermissionDeniedMsg)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.currentProjectName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.selectedImagePaths.size} صور • ${uiState.columns} أعمدة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateTo(ScreenDestination.CropSettings) },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("banner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع لإعدادات القص",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showSaveProjectDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = PrimaryIndigoSelected
                            ),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("save_project_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = stringResource(R.string.save_project),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "حفظ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Button(
                            onClick = { showExportDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("export_banner_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.export_banner),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!showControlsPanel) {
                // Organized 2-Row Equal-Sized Studio Dock (No Scattered Buttons)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row 1: Equal-Sized Columns Switcher (1 to 5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "عدد الأعمدة:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextBody
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                                    .padding(3.dp)
                            ) {
                                (1..5).forEach { col ->
                                    val isSelected = uiState.columns == col
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable { viewModel.setColumns(col) }
                                            .testTag("col_chip_$col"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$col",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSelected) PureWhite else PrimaryIndigoSelected
                                        )
                                    }
                                }
                            }
                        }

                        // Row 2: 4 Equal-Sized Tool Buttons (Reorder, Text, Design, Crop)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminousToolButton(
                                label = "الترتيب",
                                icon = Icons.Default.SpaceDashboard,
                                onClick = {
                                    bottomSheetTab = 3
                                    showControlsPanel = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dock_reorder_button")
                            )

                            LuminousToolButton(
                                label = "النص",
                                icon = Icons.Default.TextFields,
                                isHighlighted = uiState.textOverlayConfig.mode != TextOverlayMode.NONE,
                                onClick = {
                                    bottomSheetTab = 2
                                    showControlsPanel = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dock_text_button")
                            )

                            LuminousToolButton(
                                label = "التصميم",
                                icon = Icons.Default.Tune,
                                onClick = {
                                    bottomSheetTab = 1
                                    showControlsPanel = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dock_design_button")
                            )

                            LuminousToolButton(
                                label = "القص",
                                icon = Icons.Default.Crop,
                                onClick = { viewModel.navigateTo(ScreenDestination.CropSettings) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dock_crop_button")
                            )
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        val isBadgeDragEnabled = uiState.textOverlayConfig.mode == TextOverlayMode.PER_IMAGE &&
            uiState.textOverlayConfig.perImagePosition != PerImageTextPosition.BOTTOM_STRIP
        val density = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(density) > 0

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (showControlsPanel) Modifier.imePadding() else Modifier)
        ) {
            val maxPanelHeight = if (isImeVisible) maxHeight * 0.68f else maxHeight * 0.45f

            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ZoomableBannerView(
                        bannerBitmap = uiState.previewBannerBitmap,
                        layoutGeometry = uiState.previewLayoutGeometry,
                        showPreviewIndices = uiState.showPreviewIndices,
                        isProcessing = uiState.isProcessing,
                        imageCount = uiState.selectedImagePaths.size,
                        columns = uiState.columns,
                        spacingPx = uiState.previewSpacingPx,
                        outerMarginPx = uiState.previewOuterMarginPx,
                        centerLastRow = uiState.centerLastRow,
                        badgeDragEnabled = isBadgeDragEnabled,
                        showHintPill = !showControlsPanel,
                        onBadgePositionChanged = { posX, posY ->
                            viewModel.setPerImageBadgePosition(posX, posY)
                        },
                        onImageClick = { index -> tappedImageIndex = index },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Floating "Add Image" pill inside preview (hidden while typing with keyboard open)
                    if (!(showControlsPanel && isImeVisible)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, BorderIndigoLight),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = !uiState.isProcessing) {
                                    addImageLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("add_more_image_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = "إضافة صورة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "إضافة صورة",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryIndigoSelected
                                )
                            }
                        }
                    }
                }

                // Live Compact Split Controls Panel (wraps content height up to maxPanelHeight — zero wasted vertical space!)
                if (showControlsPanel) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxPanelHeight)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                        ) {
                            // Ultra-Compact Header Row: 3-Tab Switcher + Done Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, BorderIndigoLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        val tabs = listOf(
                                            Triple(1, "التصميم", Icons.Default.Tune),
                                            Triple(2, "النص", Icons.Default.TextFields),
                                            Triple(3, "الترتيب", Icons.Default.SpaceDashboard)
                                        )
                                        tabs.forEach { (tabId, title, icon) ->
                                            val isSelected = bottomSheetTab == tabId
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                                    .clickable { bottomSheetTab = tabId },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (isSelected) PureWhite else PrimaryIndigoSelected,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isSelected) PureWhite else PrimaryIndigoSelected,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { showControlsPanel = false }
                                        .testTag("close_studio_panel_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = stringResource(R.string.done),
                                            tint = PureWhite,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.done),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = PureWhite
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = BorderLight)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (bottomSheetTab) {
                                    1 -> {
                                        DesignControlsTab(
                                            uiState = uiState,
                                            viewModel = viewModel
                                        )
                                    }
                                    2 -> {
                                        TextOverlayControlsTab(
                                            uiState = uiState,
                                            viewModel = viewModel
                                        )
                                    }
                                    3 -> {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.background,
                                            border = BorderStroke(1.dp, BorderLight),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "إظهار أرقام الصور في المعاينة",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = TextBody
                                                    )
                                                    Text(
                                                        text = "للمعاينة فقط ولا تظهر عند الحفظ",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }
                                                Switch(
                                                    checked = uiState.showPreviewIndices,
                                                    onCheckedChange = { viewModel.setShowPreviewIndices(it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = PureWhite,
                                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                                    )
                                                )
                                            }
                                        }

                                        ReorderImageStrip(
                                            imagePaths = uiState.selectedImagePaths,
                                            perImageTexts = uiState.textOverlayConfig.perImageTexts,
                                            onMove = { from, to -> viewModel.moveImage(from, to) },
                                            onRemove = { index -> viewModel.removeImage(index) },
                                            onCropImage = { index ->
                                                showControlsPanel = false
                                                viewModel.openCropForImage(index)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Action Dialog when tapping any image directly in the preview
    tappedImageIndex?.let { imgIdx ->
        val imgPath = uiState.selectedImagePaths.getOrNull(imgIdx)
        if (imgPath != null) {
            var inlineText by remember(imgPath) {
                mutableStateOf(uiState.textOverlayConfig.perImageTexts[imgPath].orEmpty())
            }
            AlertDialog(
                onDismissRequest = { tappedImageIndex = null },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${imgIdx + 1}",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "الصورة رقم ${imgIdx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { tappedImageIndex = null },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "أضف نصاً على هذه الصورة أو انتقل لتعديل قصّها منفردة:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = inlineText,
                            onValueChange = { inlineText = it },
                            label = { Text("أدخل النص") },
                            placeholder = { Text("مثال: 199 ر.س أو عرض خاص") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = bannerOutlinedTextFieldColors(),
                            trailingIcon = {
                                if (inlineText.isNotEmpty()) {
                                    IconButton(onClick = { inlineText = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "مسح النص",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                tappedImageIndex = null
                                viewModel.openCropForImage(imgIdx)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderMedium),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تعديل القص",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextBody
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.setPerImageText(imgPath, inlineText)
                                tappedImageIndex = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "حفظ النص",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                },
                dismissButton = null
            )
        }
    }



    // Export Dialog with Equal-Sized Format Chips & Equal-Sized Action Buttons
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isExporting) showExportDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        stringResource(R.string.export_banner),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "اختر صيغة وجودة البنر لحفظه أو مشاركته بأعلى دقة ممكنة:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isPng = uiState.exportFormat == ExportFormat.PNG
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPng) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                            border = BorderStroke(1.5.dp, if (isPng) MaterialTheme.colorScheme.primary else BorderMedium),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setExportFormat(ExportFormat.PNG) }
                                .testTag("chip_export_png")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "PNG (نقاء كامل)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPng) PrimaryIndigoSelected else TextBody,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        val isJpg = uiState.exportFormat == ExportFormat.JPG
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isJpg) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                            border = BorderStroke(1.5.dp, if (isJpg) MaterialTheme.colorScheme.primary else BorderMedium),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setExportFormat(ExportFormat.JPG) }
                                .testTag("chip_export_jpg")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "JPG (مضغوط)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isJpg) PrimaryIndigoSelected else TextBody,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (uiState.exportFormat == ExportFormat.JPG) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("جودة JPG:", style = MaterialTheme.typography.labelMedium, color = TextDarkGray)
                                Text(
                                    "${uiState.jpgQuality}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = uiState.jpgQuality.toFloat(),
                                onValueChange = { viewModel.setJpgQuality(it.toInt()) },
                                valueRange = 50f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }

                    if (uiState.isExporting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary)
                            Text(
                                stringResource(R.string.exporting_banner),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val shareIntent = viewModel.createShareIntent(context)
                                if (shareIntent != null) {
                                    context.startActivity(shareIntent)
                                }
                                showExportDialog = false
                            }
                        },
                        enabled = !uiState.isExporting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderMedium),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_direct_button")
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.share_banner),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextBody
                        )
                    }

                    Button(
                        onClick = {
                            if (ExportHelper.hasWriteExternalStoragePermission(context)) {
                                coroutineScope.launch {
                                    viewModel.exportBannerToGallery(context)
                                    showExportDialog = false
                                }
                            } else {
                                writeStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            }
                        },
                        enabled = !uiState.isExporting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_save_to_gallery_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.save_to_gallery),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            },
            dismissButton = null
        )
    }

    // Save Project Dialog with Equal-Sized Action Buttons
    if (showSaveProjectDialog) {
        var nameInput by remember { mutableStateOf(uiState.currentProjectName) }
        AlertDialog(
            onDismissRequest = { showSaveProjectDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    stringResource(R.string.save_project),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "أدخل اسماً للمشروع للعودة إليه وتعديله في أي وقت:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(stringResource(R.string.project_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = bannerOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSaveProjectDialog = false },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderMedium),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            stringResource(R.string.cancel),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextBody
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.setProjectName(nameInput)
                            viewModel.saveCurrentProject {
                                showSaveProjectDialog = false
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            stringResource(R.string.save),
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
private fun DesignControlsTab(
    uiState: BannerUiState,
    viewModel: BannerViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Spacing Slider
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.spacing),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextBody
                )
                Text(
                    "${uiState.spacingDp} dp",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.spacingDp.toFloat(),
                onValueChange = { viewModel.setSpacing(it.toInt()) },
                valueRange = 0f..50f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slider_spacing")
            )
        }

        // Outer Margin Slider
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.outer_margin),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextBody
                )
                Text(
                    "${uiState.outerMarginDp} dp",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = uiState.outerMarginDp.toFloat(),
                onValueChange = { viewModel.setOuterMargin(it.toInt()) },
                valueRange = 0f..50f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("slider_outer_margin")
            )
        }

        // Center Incomplete Last Row Toggle
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "توسيط الصف الأخير",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextBody
                    )
                    Text(
                        text = "يوازن الصفوف الناقصة تلقائياً (مثل 5 صور)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Switch(
                    checked = uiState.centerLastRow,
                    onCheckedChange = { viewModel.setCenterLastRow(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureWhite,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("switch_center_last_row")
                )
            }
        }

        // Background Colors
        Text(
            text = stringResource(R.string.background_color),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        val colors = listOf(
            Pair("أبيض", "#FFFFFF"),
            Pair("رمادي", "#F8FAFC"),
            Pair("كريمي", "#FEF3C7"),
            Pair("وردي", "#FFE4E6"),
            Pair("داكن", "#334155"),
            Pair("كحلي", "#1E1B4B"),
            Pair("أسود", "#000000"),
            Pair("زمردي", "#ECFDF5")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(colors) { (name, hex) ->
                val color = Color(ImageProcessingUtils.parseColorSafe(hex))
                val isSelected = uiState.backgroundColorHex.equals(hex, ignoreCase = true)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.setBackgroundColor(hex) }
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else BorderMedium,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (hex == "#FFFFFF" || hex == "#FEF3C7" || hex == "#FFE4E6" || hex == "#F8FAFC" || hex == "#ECFDF5") Color.Black else PureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextDarkGray,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TextOverlayControlsTab(
    uiState: BannerUiState,
    viewModel: BannerViewModel
) {
    val textCfg = uiState.textOverlayConfig
    var showPerImageStyle by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 3-Button Mode Selector (بدون نص / نص موحد / لكل صورة)
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, BorderMedium),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                TextOverlayMode.entries.forEach { mode ->
                    val isSelected = textCfg.mode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { viewModel.setTextOverlayMode(mode) }
                            .testTag("text_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (mode) {
                                TextOverlayMode.NONE -> "بدون نص"
                                TextOverlayMode.UNIFIED_BANNER -> "نص موحد"
                                TextOverlayMode.PER_IMAGE -> "لكل صورة"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) PureWhite else TextBody,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (textCfg.mode) {
            TextOverlayMode.NONE -> {
                Text(
                    text = "اختر \"نص موحد\" لشريط عنوان أو سعر للبنر، أو \"لكل صورة\" لكتابة نص منفصل على كل صورة.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            TextOverlayMode.UNIFIED_BANNER -> {
                // Row 1: Crisp Bordered Text Input + Position Dropdown Button right next to it!
                val currentUnifiedPos = if (textCfg.bannerPosition == BannerTextPosition.TOP_HEADER) {
                    BannerTextPosition.TOP_HEADER
                } else {
                    BannerTextPosition.BOTTOM_FOOTER
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BannerTextInputField(
                        value = textCfg.unifiedText,
                        onValueChange = { viewModel.setUnifiedBannerText(it) },
                        placeholder = "أدخل النص (مثال: 199 ر.س)",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unified_text_input")
                    )

                    PositionDropdownButton(
                        selectedLabel = currentUnifiedPos.label,
                        options = listOf(
                            BannerTextPosition.BOTTOM_FOOTER to BannerTextPosition.BOTTOM_FOOTER.label,
                            BannerTextPosition.TOP_HEADER to BannerTextPosition.TOP_HEADER.label
                        ),
                        selectedValue = currentUnifiedPos,
                        onSelect = { viewModel.setBannerTextPosition(it) },
                        height = 44.dp,
                        testTag = "unified_position_dropdown"
                    )
                }

                // Row 2: Color Swatches + Bold Toggle on ONE clean compact row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CompactColorRow(
                            selectedHex = textCfg.badgeColorHex,
                            onSelectHex = { viewModel.setTextBadgeColorHex(it) }
                        )
                    }

                    CompactBoldToggle(
                        isBold = textCfg.isBold,
                        onToggle = { viewModel.setTextBold(!textCfg.isBold) },
                        height = 34.dp
                    )
                }

                // Row 3: Pure Full-Width Stepped Font Size Slider (no +/- buttons!)
                CompactFontSizeRow(
                    fontScale = textCfg.fontScale,
                    onScaleChange = { viewModel.setTextFontScale(it) }
                )
            }

            TextOverlayMode.PER_IMAGE -> {
                // Row 1: Position Dropdown + Bold + Style Toggle on ONE clean row
                val currentPerImagePos = if (textCfg.perImagePosition == PerImageTextPosition.BOTTOM_STRIP) {
                    PerImageTextPosition.BOTTOM_STRIP
                } else {
                    PerImageTextPosition.BOTTOM_BADGE
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PositionDropdownButton(
                        selectedLabel = if (currentPerImagePos == PerImageTextPosition.BOTTOM_STRIP) {
                            "شريط سفلي"
                        } else {
                            "شارة"
                        },
                        options = listOf(
                            PerImageTextPosition.BOTTOM_STRIP to "شريط أسفل الصورة",
                            PerImageTextPosition.BOTTOM_BADGE to "شارة على الصورة"
                        ),
                        selectedValue = currentPerImagePos,
                        onSelect = { viewModel.setPerImageTextPosition(it) },
                        height = 38.dp,
                        fillWidth = true,
                        modifier = Modifier.weight(1.1f),
                        testTag = "per_image_position_dropdown"
                    )

                    CompactBoldToggle(
                        isBold = textCfg.isBold,
                        onToggle = { viewModel.setTextBold(!textCfg.isBold) },
                        height = 38.dp,
                        fillWidth = true,
                        modifier = Modifier.weight(0.85f)
                    )

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (showPerImageStyle) MaterialTheme.colorScheme.primary else PureWhite,
                        border = BorderStroke(
                            1.2.dp,
                            if (showPerImageStyle) MaterialTheme.colorScheme.primary else BorderField
                        ),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { showPerImageStyle = !showPerImageStyle }
                            .testTag("text_subtab_style")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "الخط واللون",
                                tint = if (showPerImageStyle) PureWhite else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "الخط واللون",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (showPerImageStyle) PureWhite else TextBody,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (showPerImageStyle) {
                    CompactColorRow(
                        selectedHex = textCfg.badgeColorHex,
                        onSelectHex = { viewModel.setTextBadgeColorHex(it) }
                    )

                    CompactFontSizeRow(
                        fontScale = textCfg.fontScale,
                        onScaleChange = { viewModel.setTextFontScale(it) }
                    )
                } else {
                    val hasAnyPerImageText = textCfg.perImageTexts.values.any { it.isNotBlank() }
                    val showBadgeHint = textCfg.perImagePosition != PerImageTextPosition.BOTTOM_STRIP

                    if (showBadgeHint || hasAnyPerImageText) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (showBadgeHint) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenWith,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "اضغط مطولاً على الشارة في المعاينة واسحبها للكل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrimaryIndigoSelected,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            if (hasAnyPerImageText) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = ErrorRed.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable { viewModel.clearAllPerImageTexts() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = "مسح الكل",
                                            tint = ErrorRed,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "مسح الكل",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ErrorRed
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.selectedImagePaths.forEachIndexed { index, path ->
                            val currentValue = textCfg.perImageTexts[path].orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.2.dp, BorderField, RoundedCornerShape(8.dp))
                                ) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "صورة ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(2.dp)
                                            .size(16.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            color = PureWhite,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                BannerTextInputField(
                                    value = currentValue,
                                    onValueChange = { viewModel.setPerImageText(path, it) },
                                    placeholder = "نص الصورة ${index + 1}...",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("per_image_text_input_$index")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerTextInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isFocused) PureWhite else SurfaceSubtle,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.5.dp,
            color = if (isFocused) MaterialTheme.colorScheme.primary else BorderField
        ),
        modifier = modifier.height(height)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextBody),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                    if (value.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onValueChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "مسح النص",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun <T> PositionDropdownButton(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    height: Dp = 44.dp,
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String = "position_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.5.dp, BorderField),
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(height)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .then(if (fillWidth) Modifier.fillMaxSize() else Modifier.fillMaxHeight())
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = PrimaryIndigoSelected,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "تغيير مكان النص",
                    tint = PrimaryIndigoSelected,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = PureWhite
        ) {
            options.forEach { (optionValue, optionLabel) ->
                val isSelected = optionValue == selectedValue
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else TextBody
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelect(optionValue)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun bannerOutlinedTextFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = BorderField,
        focusedContainerColor = PureWhite,
        unfocusedContainerColor = SurfaceSubtle,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = TextSecondary,
        cursorColor = MaterialTheme.colorScheme.primary
    )

@Composable
private fun CompactBoldToggle(
    isBold: Boolean,
    onToggle: () -> Unit,
    height: Dp = 36.dp,
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (isBold) MaterialTheme.colorScheme.primary else PureWhite,
        border = BorderStroke(
            1.2.dp,
            if (isBold) MaterialTheme.colorScheme.primary else BorderField
        ),
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .clickable { onToggle() }
            .testTag("toggle_text_bold")
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxSize() else Modifier.fillMaxHeight())
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.FormatBold,
                contentDescription = "خط عريض",
                tint = if (isBold) PureWhite else TextBody,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "بولد",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isBold) PureWhite else TextBody,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactColorRow(
    selectedHex: String,
    onSelectHex: (String) -> Unit
) {
    val badgeColors = listOf(
        "#18181B",
        "#D97706",
        "#DC2626",
        "#059669",
        "#1E1B4B",
        "#FFFFFF"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "اللون",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextBody
        )
        badgeColors.forEach { hex ->
            val c = Color(ImageProcessingUtils.parseColorSafe(hex))
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (isSelected) 2.2.dp else 1.2.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else BorderField,
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (hex == "#FFFFFF") Color.Black else PureWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactFontSizeRow(
    fontScale: Float,
    onScaleChange: (Float) -> Unit
) {
    val minScale = 0.6f
    val maxScale = 2.2f
    val clampedScale = fontScale.coerceIn(minScale, maxScale)
    val latestScale by rememberUpdatedState(clampedScale)
    val latestOnScaleChange by rememberUpdatedState(onScaleChange)
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }

    val targetFraction = ((clampedScale - minScale) / (maxScale - minScale)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "font_slider_fraction"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.15f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "font_slider_thumb_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveTrackColor = BorderLight

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "الحجم",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextBody
        )

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = primaryColor,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    if (clampedScale != 1.0f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onScaleChange(1.0f)
                    }
                }
        ) {
            Text(
                text = "${(clampedScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "A",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted
                )

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("slider_text_size")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                isDragging = true

                                fun updateFromX(xPos: Float) {
                                    val padPx = 12.dp.toPx()
                                    val trackWidth = (size.width - padPx * 2f).coerceAtLeast(1f)
                                    val frac = ((xPos - padPx) / trackWidth).coerceIn(0f, 1f)
                                    val raw = minScale + frac * (maxScale - minScale)
                                    val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(minScale, maxScale)
                                    if (snapped != latestScale) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnScaleChange(snapped)
                                    }
                                }

                                updateFromX(down.position.x)
                                down.consume()

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    updateFromX(change.position.x)
                                    change.consume()
                                }
                                isDragging = false
                            }
                        }
                ) {
                    val padPx = 12.dp.toPx()
                    val centerY = size.height / 2f
                    val trackWidth = (size.width - padPx * 2f).coerceAtLeast(1f)
                    val trackHeight = 6.dp.toPx()
                    val trackCorner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                    // Smooth inactive capsule track
                    drawRoundRect(
                        color = inactiveTrackColor,
                        topLeft = Offset(padPx, centerY - trackHeight / 2f),
                        size = Size(trackWidth, trackHeight),
                        cornerRadius = trackCorner
                    )

                    // Subtle 100% default reference anchor mark
                    val defaultFrac = (1.0f - minScale) / (maxScale - minScale)
                    val defaultX = padPx + trackWidth * defaultFrac
                    val tickW = 2.dp.toPx()
                    val tickH = 12.dp.toPx()
                    drawRoundRect(
                        color = BorderField.copy(alpha = 0.45f),
                        topLeft = Offset(defaultX - tickW / 2f, centerY - tickH / 2f),
                        size = Size(tickW, tickH),
                        cornerRadius = CornerRadius(tickW / 2f, tickW / 2f)
                    )

                    // Smooth active filled track
                    val thumbX = padPx + trackWidth * animatedFraction
                    val activeWidth = (thumbX - padPx).coerceAtLeast(trackHeight)
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(padPx, centerY - trackHeight / 2f),
                        size = Size(activeWidth.coerceAtMost(trackWidth), trackHeight),
                        cornerRadius = trackCorner
                    )

                    val baseRadius = 10.dp.toPx() * thumbScale

                    // Subtle drag halo
                    if (isDragging) {
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.14f),
                            radius = baseRadius + 6.dp.toPx(),
                            center = Offset(thumbX, centerY)
                        )
                    }

                    // Soft drop shadow beneath floating thumb
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.14f),
                        radius = baseRadius + 1.dp.toPx(),
                        center = Offset(thumbX, centerY + 1.5.dp.toPx())
                    )

                    // Pure white floating thumb with crisp dark border ring
                    drawCircle(
                        color = PureWhite,
                        radius = baseRadius,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = baseRadius,
                        center = Offset(thumbX, centerY),
                        style = Stroke(width = 2.4.dp.toPx())
                    )

                    // Center accent dot
                    drawCircle(
                        color = primaryColor,
                        radius = 3.2.dp.toPx(),
                        center = Offset(thumbX, centerY)
                    )
                }

                Text(
                    text = "A",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextBody
                )
            }
        }
    }
}

@Composable
private fun LuminousToolButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
        border = BorderStroke(
            width = 1.dp,
            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isHighlighted) PrimaryIndigoSelected else TextBody,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
