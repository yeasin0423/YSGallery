package com.gallery.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gallery.app.PerformanceProfile
import com.gallery.app.data.MediaRepository
import com.gallery.app.ui.design.HazeSource
import com.gallery.app.ui.design.StatusBarScrim
import com.gallery.app.ui.design.ThemedRadioIndicator
import com.gallery.app.ui.design.ThemedDialog
import com.gallery.app.ui.design.ThemedTopBar
import com.gallery.app.ui.design.bottomBarContentPadding
import com.gallery.app.ui.design.pressScale
import com.gallery.app.ui.i18n.LanguageState
import com.gallery.app.ui.i18n.strings
import com.gallery.app.ui.theme.LocalAppTheme
import com.gallery.app.ui.theme.ThemeState
import com.gallery.app.ui.theme.BrightnessMode
import com.gallery.app.ui.theme.isLight
import com.gallery.app.ui.theme.presetsFor
import dev.chrisbanes.haze.HazeState

/*
 * Samsung One UI 8: the Settings hub and pages built like Samsung Settings - a compact top bar with the
 * title, grouped rounded cards with coloured circle icons, radio choices, and the "Speicher verwalten"
 * storage card.
 */

// ---------------------------------------------------------------------------------------------
// Settings root
// ---------------------------------------------------------------------------------------------

@Composable
internal fun OneUiMenuContent(
    onOpenFavorites: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDesign: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenInfo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card {
            IconRow(Icons.Rounded.Favorite, Color(0xFFF2586E), strings.favorites, onOpenFavorites)
            Divider(start = 78.dp)
            IconRow(Icons.Rounded.Delete, Color(0xFFF4731F), strings.trash, onOpenTrash)
        }
        Card {
            IconRow(Icons.Rounded.Palette, Color(0xFF7B61F0), strings.appearance, onOpenDesign)
            Divider(start = 78.dp)
            IconRow(Icons.Rounded.Settings, Color(0xFF3E7BFA), strings.general, onOpenSettings)
        }
        Card {
            IconRow(Icons.Rounded.Storage, Color(0xFF4CC34F), strings.storage, onOpenStorage)
            Divider(start = 78.dp)
            IconRow(Icons.AutoMirrored.Rounded.HelpOutline, Color(0xFF5B8DEF), strings.help, onOpenHelp)
            Divider(start = 78.dp)
            IconRow(Icons.Rounded.Info, Color(0xFF8E8E93), strings.info, onOpenInfo)
        }
    }
}

@Composable
private fun IconRow(icon: ImageVector, color: Color, title: String, onClick: () -> Unit) {
    val palette = LocalAppTheme.current.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = title,
            color = palette.onBackground,
            fontSize = 19.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Settings pages
// ---------------------------------------------------------------------------------------------

@Composable
internal fun OneUiSettingsPage(
    section: SettingsSection,
    onBack: () -> Unit,
    internalFreeBytes: Long,
    internalTotalBytes: Long,
    sdCardFreeBytes: Long?,
    sdCardTotalBytes: Long?,
    appVersionName: String,
    trashedCount: Int,
    graphicsQuality: PerformanceProfile,
    onSetGraphicsQuality: (PerformanceProfile) -> Unit,
    videoSeekSeconds: Int,
    onSetVideoSeekSeconds: (Int) -> Unit,
    deleteDirectly: Boolean,
    onSetDeleteDirectly: (Boolean) -> Unit,
    loadStorageStats: suspend () -> MediaRepository.MediaStorageStats?,
    onEmptyTrash: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTrash: () -> Unit,
    canManageAllFiles: Boolean = false,
    hasAllFilesAccess: Boolean = false,
    onRequestAllFilesAccess: () -> Unit = {}
) {
    val palette = LocalAppTheme.current.palette
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // Backdrop for the compact bar that takes over once the page's own title row scrolls away.
    val pageHaze = remember { HazeState() }
    val showPinnedBar by remember {
        derivedStateOf { scroll.value > with(density) { 56.dp.toPx() } }
    }
    val title = when (section) {
        SettingsSection.DESIGN -> strings.appearance
        SettingsSection.SETTINGS -> strings.general
        SettingsSection.STORAGE -> strings.manageStorage
        SettingsSection.HELP -> strings.help
        SettingsSection.INFO -> strings.info
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HazeSource(pageHaze, Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(bottom = bottomBarContentPadding(24.dp))
            ) {
                // A compact top bar on every page: chevron and title side by side, right at the top.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackChevron(onBack)
                    Text(title, color = palette.onBackground, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (section) {
                        SettingsSection.DESIGN -> AppearanceContent()
                        SettingsSection.SETTINGS -> GeneralContent(
                            graphicsQuality = graphicsQuality,
                            onSetGraphicsQuality = onSetGraphicsQuality,
                            videoSeekSeconds = videoSeekSeconds,
                            onSetVideoSeekSeconds = onSetVideoSeekSeconds,
                            deleteDirectly = deleteDirectly,
                            onSetDeleteDirectly = onSetDeleteDirectly,
                            canManageAllFiles = canManageAllFiles,
                            hasAllFilesAccess = hasAllFilesAccess,
                            onRequestAllFilesAccess = onRequestAllFilesAccess
                        )
                        SettingsSection.STORAGE -> StorageContent(
                            internalFreeBytes, internalTotalBytes, sdCardFreeBytes, sdCardTotalBytes,
                            trashedCount, loadStorageStats, onEmptyTrash, onOpenLibrary, onOpenTrash
                        )
                        SettingsSection.HELP -> HelpContent()
                        SettingsSection.INFO -> InfoContent(appVersionName)
                    }
                }
            }
        }

        // Keep the page's content from showing through the status bar while it scrolls.
        StatusBarScrim(Modifier.align(Alignment.TopCenter))

        if (showPinnedBar) {
            ThemedTopBar(
                title = title,
                onBack = onBack,
                hazeState = pageHaze,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun BackChevron(onBack: () -> Unit) {
    val palette = LocalAppTheme.current.palette
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, strings.back, tint = palette.onBackground, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun AppearanceContent() {
    val context = LocalContext.current
    val currentLanguage = ThemeState.designLanguage
    val currentPalette = ThemeState.palette
    val lightMode = currentPalette.isLight
    var showCustomEditor by remember { mutableStateOf(false) }

    Header(strings.appearanceModeHeader)
    ChoiceCard(
        options = BrightnessMode.entries,
        selected = ThemeState.brightnessMode,
        label = { mode ->
            when (mode) {
                BrightnessMode.SYSTEM -> strings.automatic
                BrightnessMode.LIGHT -> strings.light
                BrightnessMode.DARK -> strings.dark
            }
        }
    ) { mode -> ThemeState.setBrightnessMode(context, mode) }
    Header(strings.accentColorHeader)
    Card {
        Box(modifier = Modifier.padding(20.dp)) {
            PaletteRow(
                presets = presetsFor(currentLanguage, lightMode),
                currentPaletteId = currentPalette.id,
                onSelectPreset = { preset -> ThemeState.apply(preset, context = context) },
                onOpenCustomEditor = { showCustomEditor = true }
            )
        }
    }
    Footer(
        "${strings.paletteLabel(currentPalette, pickedWallpaperAccent(context) != null)}. " +
            strings.accentFooterText
    )

    if (showCustomEditor) {
        CustomAccentDialog(
            lightMode = lightMode,
            initialAccent = currentPalette.accent,
            onConfirm = { accent ->
                applyCustomAccent(context, lightMode, accent)
                showCustomEditor = false
            },
            onDismiss = { showCustomEditor = false }
        )
    }
}

@Composable
private fun GeneralContent(
    graphicsQuality: PerformanceProfile,
    onSetGraphicsQuality: (PerformanceProfile) -> Unit,
    videoSeekSeconds: Int,
    onSetVideoSeekSeconds: (Int) -> Unit,
    deleteDirectly: Boolean,
    onSetDeleteDirectly: (Boolean) -> Unit,
    canManageAllFiles: Boolean,
    hasAllFilesAccess: Boolean,
    onRequestAllFilesAccess: () -> Unit
) {
    Header(strings.graphicsQuality)
    ChoiceCard(PerformanceProfile.entries, graphicsQuality, { graphicsQualityLabel(it) }) { onSetGraphicsQuality(it) }
    Footer(strings.qualityDescription(graphicsQuality))

    Header(strings.seekDuration)
    ChoiceCard(listOf(5, 10, 15, 30), videoSeekSeconds, { strings.secondsLabel(it) }) { onSetVideoSeekSeconds(it) }
    Footer(strings.seekDurationDescription)

    // Deletion: the trash is the default, but the system dialog can be skipped by deleting at once.
    Header(strings.deletingHeader)
    ChoiceCard(
        options = listOf(false, true),
        selected = deleteDirectly,
        label = { if (it) strings.deletePermanently else strings.moveToTrash }
    ) { onSetDeleteDirectly(it) }
    Footer(strings.deleteDirectlyDescription)

    if (canManageAllFiles) {
        Header(strings.permissions)
        Card {
            PermissionRow(granted = hasAllFilesAccess, onOpen = onRequestAllFilesAccess)
        }
        Footer(strings.allFilesDescription)
    }
}

/** One UI settings row: title, status under it, chevron on the right; opens the system all-files page. */
@Composable
private fun PermissionRow(granted: Boolean, onOpen: () -> Unit) {
    val palette = LocalAppTheme.current.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(strings.allFilesAccess, color = palette.onBackground, fontSize = 19.sp)
            Text(
                text = if (granted) strings.allFilesGranted else strings.allFilesNotGranted,
                color = if (granted) palette.accent else palette.textMuted,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null,
            tint = palette.textMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun HelpContent() {
    Paragraph(strings.helpIntro)
    HelpTopic(strings.videoPlayback, strings.videoPlaybackDescription)
    HelpTopic(strings.textEditing, strings.textTapHint)
    HelpTopic(strings.helpBlurTitle, strings.helpBlurBody)
    HelpTopic(strings.helpSelectionTitle, strings.helpSelectionBody)
    HelpTopic(strings.helpCameraRollTitle, strings.helpCameraRollBody)
    HelpTopic(strings.helpTrashTitle, strings.helpTrashBody)
    HelpTopic(strings.helpExternalEditTitle, strings.helpExternalEditBody)
    HelpTopic(strings.helpFullscreenTitle, strings.helpFullscreenBody)
}

/** One help topic: a bold title and a readable paragraph in its own card. */
@Composable
private fun HelpTopic(title: String, body: String) {
    val palette = LocalAppTheme.current.palette
    Card {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = palette.onBackground, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.textMuted, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
private fun InfoContent(appVersionName: String) {
    val context = LocalContext.current
    val palette = LocalAppTheme.current.palette
    val appName = APP_FULL_NAME
    val rows = listOf(
        strings.appNameLabel to appName,
        strings.appVersion to appVersionName.ifBlank { strings.unknown },
        strings.design to ThemeState.designLanguage.displayName,
        strings.colorPaletteLabel to
            strings.paletteLabel(ThemeState.palette, pickedWallpaperAccent(context) != null),
        strings.language to LanguageState.language.displayName
    )
    // Five quick taps on the version row reveal a little dedication.
    var versionTaps by remember { mutableStateOf(0) }
    var lastVersionTapAt by remember { mutableLongStateOf(0L) }
    var showEasterEgg by remember { mutableStateOf(false) }
    Card {
        rows.forEachIndexed { index, (title, value) ->
            if (index > 0) Divider(start = 22.dp)
            val isVersionRow = title == strings.appVersion
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isVersionRow) {
                            Modifier.clickable {
                                val now = System.currentTimeMillis()
                                if (now - lastVersionTapAt > 1500L) versionTaps = 0
                                lastVersionTapAt = now
                                versionTaps++
                                if (versionTaps >= 5) {
                                    versionTaps = 0
                                    showEasterEgg = true
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 22.dp, vertical = 15.dp)
            ) {
                Text(title, color = palette.onBackground, fontSize = 19.sp)
                Text(value, color = palette.accent, fontSize = 15.sp)
            }
        }
    }

    if (showEasterEgg) {
        // No button: the dedication is just for looking at. Tapping outside or pressing Back closes it.
        ThemedDialog(
            onDismissRequest = { showEasterEgg = false },
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "💜", fontSize = 38.sp)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.easterEggMessage,
                        color = palette.onBackground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = strings.easterEggNote,
                        color = palette.textMuted,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }
}

/** Samsung choice list: title (and grey description) with a radio button on the right. */
@Composable
private fun <T> ChoiceCard(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    description: ((T) -> String)? = null,
    onSelect: (T) -> Unit
) {
    val palette = LocalAppTheme.current.palette
    Card {
        options.forEachIndexed { index, option ->
            if (index > 0) Divider(start = 22.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(option) }
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label(option), color = palette.onBackground, fontSize = 19.sp)
                    if (description != null) {
                        Text(description(option), color = palette.textMuted, fontSize = 14.sp, lineHeight = 18.sp)
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                ThemedRadioIndicator(selected = option == selected)
            }
        }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalAppTheme.current.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(palette.surface),
        content = content
    )
}

@Composable
private fun Divider(start: androidx.compose.ui.unit.Dp) {
    val palette = LocalAppTheme.current.palette
    Box(
        modifier = Modifier
            .padding(start = start, end = 20.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.onBackground.copy(alpha = 0.08f))
    )
}

@Composable
private fun Header(text: String) {
    val palette = LocalAppTheme.current.palette
    Text(
        text = text,
        color = palette.textMuted,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 22.dp, top = 8.dp)
    )
}

@Composable
private fun Footer(text: String) {
    val palette = LocalAppTheme.current.palette
    Text(text, color = palette.textMuted, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 22.dp))
}

/** A full-size explanation under a section header, for text that is part of the setting itself. */
@Composable
private fun Paragraph(text: String) {
    val palette = LocalAppTheme.current.palette
    Text(
        text = text,
        color = palette.onBackground.copy(alpha = 0.88f),
        fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier.padding(horizontal = 22.dp)
    )
}

// ---------------------------------------------------------------------------------------------
// Storage
// ---------------------------------------------------------------------------------------------

private val OneUiPhotoColor = Color(0xFFF0506E)
private val OneUiVideoColor = Color(0xFF8E54E9)
private val OneUiTrashColor = Color(0xFFB4DC1E)
private val OneUiOtherColor = Color(0xFF34B6D6)

@Composable
private fun StorageContent(
    internalFreeBytes: Long,
    internalTotalBytes: Long,
    sdCardFreeBytes: Long?,
    sdCardTotalBytes: Long?,
    trashedCount: Int,
    loadStorageStats: suspend () -> MediaRepository.MediaStorageStats?,
    onEmptyTrash: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val palette = LocalAppTheme.current.palette
    val light = palette.isLight
    val stats by produceState<MediaRepository.MediaStorageStats?>(initialValue = null) { value = loadStorageStats() }
    val current = stats
    val volumes = storageVolumes(current, internalFreeBytes, internalTotalBytes, sdCardFreeBytes, sdCardTotalBytes)
    val photos = volumes.sumOf { it.photos }
    val videos = volumes.sumOf { it.videos }
    val trash = volumes.sumOf { it.trash }

    // One storage card per volume with its soft purple glow; swipe sideways to the SD card.
    StorageVolumePager(volumes = volumes) { volume ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (light) {
                        Brush.verticalGradient(listOf(Color(0xFFF3ECF6), Color(0xFFFFFFFF)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF3B3240), Color(0xFF2A2A2E)))
                    }
                )
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            val total = volume.total
            // The bar and the percentage fill up from 0 when the card appears.
            val grow = remember { androidx.compose.animation.core.Animatable(0f) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                grow.animateTo(1f, androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            }
            val g = grow.value
            Text(volume.label, color = palette.onBackground, fontSize = 18.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${(volume.used * 100f / total * g).toInt()}%", color = palette.onBackground, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                Text(" ${strings.usedWord}", color = palette.onBackground, fontSize = 17.sp, modifier = Modifier.padding(bottom = 7.dp))
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    "${formatStorageSize(volume.used)} / ${formatStorageSize(volume.totalBytes)}",
                    color = palette.onBackground,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(if (light) Color(0xFFD9D9DD) else Color(0xFF58585C))
            ) {
                listOf(volume.photos to OneUiPhotoColor, volume.videos to OneUiVideoColor, volume.trash to OneUiTrashColor, volume.other to OneUiOtherColor)
                    .filter { it.first > 0L }
                    .forEach { (bytes, color) ->
                        Box(
                            modifier = Modifier
                                .weight((bytes.toFloat() / total).coerceAtLeast(0.004f) * g + 0.00001f)
                                .fillMaxHeight()
                                .background(color)
                        )
                    }
                val rest = (volume.free.toFloat() + volume.used.toFloat() * (1f - g)) / total
                if (rest > 0f) Spacer(modifier = Modifier.weight(rest))
            }
            Spacer(modifier = Modifier.height(12.dp))
            LegendRow(OneUiPhotoColor, strings.legendPhotos, volume.photos, onOpenLibrary)
            LegendRow(OneUiVideoColor, strings.legendVideos, volume.videos, onOpenLibrary)
            LegendRow(OneUiTrashColor, strings.recentlyDeleted, volume.trash, onOpenTrash)
            LegendRow(OneUiOtherColor, strings.legendOther, volume.other, null)
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.onBackground.copy(alpha = 0.12f)))
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SplitStat(strings.storageAvailable, formatStorageSize(volume.free), Modifier.weight(1f))
                Box(modifier = Modifier.width(1.dp).height(44.dp).background(palette.onBackground.copy(alpha = 0.15f)))
                SplitStat(strings.trash, formatStorageSize(volume.trash), Modifier.weight(1f))
            }
        }
    }

    // "Vorschläge": explanatory text with a pill button underneath on the right.
    Text(
        strings.suggestions,
        color = palette.onBackground,
        fontSize = 21.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 22.dp)
    )
    if (trashedCount > 0) {
        Suggestion(
            text = if (current == null) strings.storageCalculating else strings.freeUpTrash(formatStorageSize(trash)),
            button = strings.emptyTrashAction,
            onClick = onEmptyTrash
        )
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(1.dp).background(palette.onBackground.copy(alpha = 0.10f)))
    }
    Suggestion(
        text = if (current == null) strings.storageCalculating else strings.reviewMediaMessage(formatStorageSize(photos + videos)),
        button = strings.reviewMedia,
        onClick = onOpenLibrary
    )
}

@Composable
private fun LegendRow(color: Color, label: String, bytes: Long, onClick: (() -> Unit)?) {
    val palette = LocalAppTheme.current.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, color = palette.onBackground, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(formatStorageSize(bytes), color = palette.onBackground.copy(alpha = 0.85f), fontSize = 16.sp)
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            null,
            tint = palette.onBackground.copy(alpha = if (onClick != null) 0.7f else 0f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SplitStat(label: String, value: String, modifier: Modifier) {
    val palette = LocalAppTheme.current.palette
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = palette.textMuted, fontSize = 16.sp, maxLines = 1)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, color = palette.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Suggestion(text: String, button: String, onClick: () -> Unit) {
    val palette = LocalAppTheme.current.palette
    val interaction = remember { MutableInteractionSource() }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(text, color = palette.onBackground, fontSize = 17.sp, lineHeight = 23.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .align(Alignment.End)
                .pressScale(interaction, 0.96f)
                .clip(CircleShape)
                .background(palette.onBackground.copy(alpha = if (palette.isLight) 0.08f else 0.16f))
                .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            Text(button, color = palette.onBackground, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** "843,5 MB" / "62,42 GB" in the app language. */
internal fun formatStorageSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    val locale = LanguageState.locale
    return when {
        gb >= 1.0 -> String.format(locale, "%.2f GB", gb)
        mb >= 1.0 -> String.format(locale, "%.1f MB", mb)
        else -> String.format(locale, "%.0f KB", kb)
    }
}
