package com.symo.banner.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.symo.banner.ui.theme.BorderIndigoLight
import com.symo.banner.ui.theme.BorderLight
import com.symo.banner.ui.theme.BorderMedium
import com.symo.banner.ui.theme.ErrorRed
import com.symo.banner.ui.theme.PrimaryIndigoSelected
import com.symo.banner.ui.theme.PureWhite
import com.symo.banner.ui.theme.TextBody
import com.symo.banner.ui.theme.TextDarkGray
import com.symo.banner.ui.theme.TextMuted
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
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        val isBadgeDragEnabled = uiState.textOverlayConfig.mode == TextOverlayMode.PER_IMAGE &&
            uiState.textOverlayConfig.perImagePosition != PerImageTextPosition.BOTTOM_STRIP

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (showControlsPanel) Modifier.imePadding() else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .weight(if (showControlsPanel) 0.45f else 1f)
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

                // Floating "Add Image" pill inside preview
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BorderIndigoLight),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(enabled = !uiState.isProcessing) {
                            addImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("add_more_image_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "إضافة صورة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "إضافة صورة",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryIndigoSelected
                        )
                    }
                }
            }

            // Live Non-Modal Split Controls Panel (keeps preview bright & visible on top!)
            if (showControlsPanel) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Compact Header Row: 3-Tab Switcher + Done/Collapse Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, BorderIndigoLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                                .clip(RoundedCornerShape(8.dp))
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

                            FilledTonalButton(
                                onClick = { showControlsPanel = false },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = PureWhite
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("close_studio_panel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.done),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.done),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        HorizontalDivider(color = BorderLight)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, BorderLight),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "إظهار أرقام الصور في المعاينة",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = TextBody
                                                )
                                                Text(
                                                    text = "تساعدك في الترتيب ولا تظهر في الصورة المحفوظة",
                                                    style = MaterialTheme.typography.bodySmall,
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
                            Spacer(modifier = Modifier.height(6.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Spacing Slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.spacing),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextBody
                )
                Text(
                    "${uiState.spacingDp} dp",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                    .height(28.dp)
                    .testTag("slider_spacing")
            )
        }

        // Outer Margin Slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.outer_margin),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextBody
                )
                Text(
                    "${uiState.outerMarginDp} dp",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                    .height(28.dp)
                    .testTag("slider_outer_margin")
            )
        }

        // Center Incomplete Last Row Toggle
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "توسيط الصف الأخير",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextBody
                    )
                    Text(
                        text = "يوازن الصفوف الناقصة تلقائياً (مثل 5 صور)",
                        style = MaterialTheme.typography.bodySmall,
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

        HorizontalDivider(color = BorderLight)

        // Background Colors
        Text(
            text = stringResource(R.string.background_color),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        val colors = listOf(
            Pair("أبيض", "#FFFFFF"),
            Pair("رمادي فاتح", "#F8FAFC"),
            Pair("كريمي", "#FEF3C7"),
            Pair("وردي", "#FFE4E6"),
            Pair("داكن", "#334155"),
            Pair("كحلي", "#1E1B4B"),
            Pair("أسود", "#000000"),
            Pair("زمردي", "#ECFDF5")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(colors) { (name, hex) ->
                val color = Color(ImageProcessingUtils.parseColorSafe(hex))
                val isSelected = uiState.backgroundColorHex.equals(hex, ignoreCase = true)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.setBackgroundColor(hex) }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 3-Way Mode Selector
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextOverlayMode.entries.forEach { mode ->
                    val isSelected = textCfg.mode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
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
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) PureWhite else TextBody,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (textCfg.mode == TextOverlayMode.NONE) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "اختر \"نص موحد\" لإضافة عنوان أو عرض للبنر بالكامل، أو \"لكل صورة\" لكتابة نص منفصل على كل صورة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            // Unified or Per-Image Input
            if (textCfg.mode == TextOverlayMode.UNIFIED_BANNER) {
                OutlinedTextField(
                    value = textCfg.unifiedText,
                    onValueChange = { viewModel.setUnifiedBannerText(it) },
                    label = { Text("أدخل النص") },
                    placeholder = { Text("مثال: 199 ر.س أو خصم خاص") },
                    singleLine = true,
                    trailingIcon = {
                        if (textCfg.unifiedText.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setUnifiedBannerText("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "مسح النص",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unified_text_input")
                )

                // Position Picker for Unified Banner Text (Header or Footer strip only — no corner badge)
                Text(
                    text = "مكان الشريط في البنر",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextBody
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val unifiedPositions = listOf(
                        BannerTextPosition.BOTTOM_FOOTER,
                        BannerTextPosition.TOP_HEADER
                    )
                    unifiedPositions.forEach { pos ->
                        val isSelected = textCfg.bannerPosition == pos ||
                            (pos == BannerTextPosition.BOTTOM_FOOTER && textCfg.bannerPosition == BannerTextPosition.TOP_CORNER)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                            border = BorderStroke(
                                1.2.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else BorderMedium
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setBannerTextPosition(pos) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = pos.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) PrimaryIndigoSelected else TextBody,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                // Position Picker for Per-Image Text (Strip below photo vs Draggable floating badge)
                Text(
                    text = "شكل ومكان النص",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextBody
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isStripSelected = textCfg.perImagePosition == PerImageTextPosition.BOTTOM_STRIP
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isStripSelected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                        border = BorderStroke(
                            1.2.dp,
                            if (isStripSelected) MaterialTheme.colorScheme.primary else BorderMedium
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.setPerImageTextPosition(PerImageTextPosition.BOTTOM_STRIP) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "شريط أسفل الصورة",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isStripSelected) PrimaryIndigoSelected else TextBody,
                                maxLines = 1
                            )
                        }
                    }

                    val isBadgeSelected = textCfg.perImagePosition != PerImageTextPosition.BOTTOM_STRIP
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isBadgeSelected) MaterialTheme.colorScheme.primaryContainer else PureWhite,
                        border = BorderStroke(
                            1.2.dp,
                            if (isBadgeSelected) MaterialTheme.colorScheme.primary else BorderMedium
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.setPerImageTextPosition(PerImageTextPosition.BOTTOM_BADGE) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "شارة على الصورة",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isBadgeSelected) PrimaryIndigoSelected else TextBody,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (textCfg.perImagePosition != PerImageTextPosition.BOTTOM_STRIP) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, BorderIndigoLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenWith,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "اضغط مطولاً على أي شارة في المعاينة واسحبها لتحديد مكانها للكل",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryIndigoSelected
                            )
                        }
                    }
                }
            }

            // Badge Color & Bold Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "لون الشارة",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextBody
                )
                Text(
                    text = "وزن الخط",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextBody
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeColors = listOf(
                    "#18181B",
                    "#D97706",
                    "#DC2626",
                    "#059669",
                    "#1E1B4B",
                    "#FFFFFF"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    badgeColors.forEach { hex ->
                        val c = Color(ImageProcessingUtils.parseColorSafe(hex))
                        val isSelected = textCfg.badgeColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else BorderMedium,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setTextBadgeColorHex(hex) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (hex == "#FFFFFF") Color.Black else PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Bold Toggle Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (textCfg.isBold) MaterialTheme.colorScheme.primary else PureWhite,
                    border = BorderStroke(
                        1.2.dp,
                        if (textCfg.isBold) MaterialTheme.colorScheme.primary else BorderMedium
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.setTextBold(!textCfg.isBold) }
                        .testTag("toggle_text_bold")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatBold,
                            contentDescription = "خط عريض",
                            tint = if (textCfg.isBold) PureWhite else TextBody,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "بولد",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (textCfg.isBold) PureWhite else TextBody
                        )
                    }
                }
            }

            // Smooth, Low-Sensitivity Font Size Slider + Step Buttons (60% .. 220%)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حجم الخط",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextBody
                    )
                    Text(
                        text = "${(textCfg.fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, BorderMedium),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = textCfg.fontScale > 0.61f) {
                                    val next = (((textCfg.fontScale - 0.1f) * 10f).roundToInt() / 10f).coerceIn(0.6f, 2.2f)
                                    viewModel.setTextFontScale(next)
                                }
                                .testTag("text_size_decrease")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "تصغير الخط",
                                    tint = if (textCfg.fontScale > 0.61f) MaterialTheme.colorScheme.primary else TextMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Slider(
                            value = textCfg.fontScale.coerceIn(0.6f, 2.2f),
                            onValueChange = { raw ->
                                val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.6f, 2.2f)
                                if (snapped != textCfg.fontScale) {
                                    viewModel.setTextFontScale(snapped)
                                }
                            },
                            valueRange = 0.6f..2.2f,
                            steps = 15,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("slider_text_size")
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, BorderMedium),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = textCfg.fontScale < 2.19f) {
                                    val next = (((textCfg.fontScale + 0.1f) * 10f).roundToInt() / 10f).coerceIn(0.6f, 2.2f)
                                    viewModel.setTextFontScale(next)
                                }
                                .testTag("text_size_increase")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "تكبير الخط",
                                    tint = if (textCfg.fontScale < 2.19f) MaterialTheme.colorScheme.primary else TextMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Per-Image Text Inputs List
            if (textCfg.mode == TextOverlayMode.PER_IMAGE) {
                HorizontalDivider(color = BorderLight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "النصوص لكل صورة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (textCfg.perImageTexts.values.any { it.isNotBlank() }) {
                        TextButton(
                            onClick = { viewModel.clearAllPerImageTexts() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "مسح الكل",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ErrorRed
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.selectedImagePaths.forEachIndexed { index, path ->
                        val currentValue = textCfg.perImageTexts[path].orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, BorderLight, RoundedCornerShape(10.dp))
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
                                        .padding(3.dp)
                                        .size(18.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = PureWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = currentValue,
                                onValueChange = { viewModel.setPerImageText(path, it) },
                                label = { Text("أدخل النص") },
                                placeholder = { Text("نص الصورة ${index + 1}...") },
                                singleLine = true,
                                trailingIcon = {
                                    if (currentValue.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setPerImageText(path, "") }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "مسح",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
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
