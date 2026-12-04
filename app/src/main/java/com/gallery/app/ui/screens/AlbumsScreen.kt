package com.gallery.app.ui.screens
import com.gallery.app.ui.i18n.strings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.gallery.app.model.AlbumItem
import com.gallery.app.model.MediaItem
import com.gallery.app.ui.components.LargeHeader
import com.gallery.app.ui.components.MediaGridItem
import com.gallery.app.ui.components.PickerTopBar
import com.gallery.app.ui.components.SelectionTopBar
import com.gallery.app.ui.components.detectDragSelect
import com.gallery.app.ui.components.detectPinchToZoomGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalHapticFeedback
import com.gallery.app.ui.design.DialogButton
import com.gallery.app.ui.design.DialogButtonStyle
import com.gallery.app.ui.design.MenuEntry
import com.gallery.app.ui.design.ThemedButton
import com.gallery.app.ui.design.ThemedCard
import com.gallery.app.ui.design.ThemedDialog
import com.gallery.app.ui.design.ThemedIconButton
import com.gallery.app.ui.design.ThemedPopupMenu
import com.gallery.app.ui.design.ThemedRadioIndicator
import com.gallery.app.ui.design.ThemedSheet
import com.gallery.app.ui.design.ThemedTextField
import com.gallery.app.ui.design.ThemedTopBar
import com.gallery.app.ui.design.bottomBarContentPadding
import androidx.compose.foundation.layout.statusBarsPadding
import com.gallery.app.ui.theme.LocalAppTheme
import com.gallery.app.ui.theme.destructive
import com.gallery.app.ui.theme.onAccent
import dev.chrisbanes.haze.HazeState
import com.gallery.app.ui.design.HazeSource
import com.gallery.app.ui.design.albumNavSpec
import com.gallery.app.ui.design.albumNavTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.size.Precision
import com.gallery.app.ui.components.thumbnailRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.gallery.app.ui.design.MediaZoomTransition
import com.gallery.app.ui.design.StatusBarScrim
import kotlin.math.abs

/**
 * Albums tab. Root albums are laid out as 3 columns of rounded covers with name and count on the photo.
 * The ⋮ menu (or a pinch) changes how many albums share a row.
 *
 * Inside an album a frosted top bar with back navigation replaces the large header; sub-albums and the
 * album's media follow. A pinch changes the media grid. Swiping right opens One UI's album drawer.
 * Album actions open as a popup anchored on the tile.
 */
@Composable
fun AlbumsScreen(
    albums: List<AlbumItem>,
    isSdCardAvailable: Boolean,
    onAlbumClick: (AlbumItem) -> Unit,
    onOpenTrash: () -> Unit = {},
    onCreateAlbum: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    currentAlbum: AlbumItem? = null,
    breadcrumbs: List<AlbumItem> = emptyList(),
    albumMedia: List<MediaItem> = emptyList(),
    columnCount: Int = 3,
    onBreadcrumbClick: (Int) -> Unit = {},
    onCreateSubAlbum: (AlbumItem, String) -> Unit = { _, _ -> },
    onMediaItemClick: (MediaItem, Int) -> Unit = { _, _ -> },
    // Top-level albums (for One UI's album drawer inside an album) and grid sizes
    rootAlbums: List<AlbumItem> = emptyList(),
    /** Bucket id of the album whose media and sub-albums are currently loaded. */
    loadedAlbumKey: String? = null,
    albumColumns: Int? = null,
    onSetAlbumColumns: (Int) -> Unit = {},
    subAlbumColumns: Int? = null,
    onSetSubAlbumColumns: (Int) -> Unit = {},
    onZoomIn: () -> Unit = {},
    onZoomOut: () -> Unit = {},
    onOpenRootAlbum: (AlbumItem) -> Unit = {},
    // Hidden albums support
    hiddenAlbums: List<AlbumItem> = emptyList(),
    onHideAlbum: (AlbumItem) -> Unit = {},
    onUnhideAlbum: (String) -> Unit = {},
    // Overlay detail viewer state
    selectedDetailIndex: Int? = null,
    onCloseDetail: () -> Unit = {},
    onDetailIndexChanged: (Int) -> Unit = {},
    onTrashItem: (MediaItem) -> Unit = {},
    onDeletePermanently: (MediaItem) -> Unit = {},
    onRenameItem: (MediaItem, String) -> Unit = { _, _ -> },
    isFavorite: (Long) -> Boolean = { false },
    onToggleFavorite: (Long) -> Unit = {},
    // Album management actions
    onRenameAlbum: (AlbumItem, String) -> Unit = { _, _ -> },
    onDeleteAlbum: (AlbumItem) -> Unit = {},
    onMigrateAlbum: (AlbumItem, Boolean) -> Unit = { _, _ -> },
    graphicsQuality: com.gallery.app.PerformanceProfile = com.gallery.app.PerformanceProfile.MEDIUM,
    // Multi-select for the media inside an album (same selection state as the Bilder tab)
    isSelectionMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    onStartSelection: (Long) -> Unit = {},
    onToggleSelection: (Long) -> Unit = {},
    onSetSelection: (Long, Boolean) -> Unit = { _, _ -> },
    onUpdateSelectedIds: (Set<Long>) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onDeselectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    /** Enters selection mode with nothing selected yet. */
    onEnterSelection: () -> Unit = {},
    // Album order: the sort chosen in the ⋮ menu, and moving one album from its own menu.
    albumSort: com.gallery.app.model.AlbumSort = com.gallery.app.model.AlbumSort.STANDARD,
    onSetAlbumSort: (com.gallery.app.model.AlbumSort) -> Unit = {},
    onMoveAlbum: (AlbumItem, Int, Boolean) -> Unit = { _, _, _ -> },
    /** The album list rearranged by dragging, as bucket ids in the new order. */
    onReorderAlbums: (List<String>) -> Unit = {},
    /** Which external volume "move" writes to: an SD card, or USB storage when that is all there is. */
    externalKind: com.gallery.app.util.StorageKind = com.gallery.app.util.StorageKind.SD_CARD,
    /** Only the albums on this storage in the album list; null shows all. */
    storageFilter: com.gallery.app.util.StorageKind? = null,
    onSetStorageFilter: (com.gallery.app.util.StorageKind?) -> Unit = {},
    /** How much an album holds, for the "move to..." dialog; loaded when that dialog opens. */
    albumBytes: suspend (AlbumItem) -> Long = { 0L },
    /** Free space per storage, for the move dialogs. */
    freeByStorage: Map<com.gallery.app.util.StorageKind, Long> = emptyMap(),
    /** Every visible album, root and nested alike, for the name search - not just this level's. */
    allAlbumsFlat: List<AlbumItem> = emptyList(),
    /** Opens a search result directly, wherever it sits in the folder tree. */
    onJumpToAlbum: (AlbumItem) -> Unit = {},
    /** Hides every ticked album at once. */
    onHideAlbums: (List<AlbumItem>) -> Unit = {},
    /** Moves every ticked album to the other storage at once. */
    onMigrateAlbums: (List<AlbumItem>, Boolean) -> Unit = { _, _ -> },
    /** Opens the settings hub from the ⋮ menu. */
    onOpenSettings: () -> Unit = {},
    /** Whether deleting skips the trash; only the viewer's confirmation wording needs it. */
    deleteDirectly: Boolean = false,
    /** Another app is picking a photo: show the picker bar and confirm from the preview. */
    pickMode: Boolean = false,
    /** The caller takes several items: tiles are tickable and the bar confirms the whole selection. */
    pickMultiple: Boolean = false,
    pickSelectedIds: Set<Long> = emptySet(),
    /** In pick mode, which kinds the caller accepts; the album grid hides the rest. */
    pickImages: Boolean = true,
    pickVideos: Boolean = true,
    /** Bucket ids of albums holding an accepted item; null when every album qualifies. */
    pickAlbumIds: Set<String>? = null,
    onTogglePick: (MediaItem) -> Unit = {},
    onConfirmPick: () -> Unit = {},
    onCancelPick: () -> Unit = {},
    onPickItem: (MediaItem) -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateSubDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showStorageMenu by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf<Rect?>(null) }
    var showSubAlbumMenu by remember { mutableStateOf(false) }
    var subAlbumMenuAnchor by remember { mutableStateOf<Rect?>(null) }
    var showManageHiddenDialog by remember { mutableStateOf(false) }
    // Searching by name happens in the album list itself: the search icon turns into a field in the
    // header, and the albums that do not match simply drop out of the grid below it.
    var albumSearchOpen by remember { mutableStateOf(false) }
    // Album selection, entered from an album's own menu ("Select") rather than by holding, so holding
    // still arranges the list. While it is on, a tap ticks an album and holding does nothing.
    var albumSelectMode by remember { mutableStateOf(false) }
    var selectedAlbumIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveAlbumsDialog by remember { mutableStateOf(false) }
    var albumSearchQuery by remember { mutableStateOf("") }
    var contextMenuAlbum by remember { mutableStateOf<AlbumItem?>(null) }
    var contextAnchor by remember { mutableStateOf<Rect?>(null) }
    var albumToRename by remember { mutableStateOf<AlbumItem?>(null) }
    var albumToDelete by remember { mutableStateOf<AlbumItem?>(null) }
    var albumToMigrate by remember { mutableStateOf<AlbumItem?>(null) }
    var albumToHide by remember { mutableStateOf<AlbumItem?>(null) }

    val theme = LocalAppTheme.current
    val palette = theme.palette
    val albumsHaze = remember { HazeState() }
    val isInsideAlbum = currentAlbum != null
    // A multi-select pick turns the album's media into tickable tiles.
    val pickSelectionMode = pickMode && pickMultiple
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current

    // The album list lets the user choose how many albums share a row.
    val rootColumns = albumColumns ?: 3
    val subColumns = subAlbumColumns ?: 3
    val outerPadding = if (isInsideAlbum) theme.shapes.gridHorizontalPadding else 16.dp
    val horizontalSpacing = if (isInsideAlbum) theme.shapes.gridSpacing else if (rootColumns >= 4) 8.dp else 12.dp
    val verticalSpacing = if (isInsideAlbum) theme.shapes.gridSpacing else if (rootColumns >= 4) 14.dp else 20.dp
    // Section rows inside an album need their own inset when the media grid runs edge-to-edge.
    val sectionInset = if (outerPadding < 8.dp) 16.dp else 4.dp
    val displayAlbumMedia = if (pickMode && (!pickImages || !pickVideos)) {
        // The caller only takes one kind: hide the other, so a photo picker never offers videos.
        albumMedia.filter { if (it.isVideo) pickVideos else pickImages }
    } else {
        albumMedia
    }
    // An album holding only the kind the caller does not accept would open onto an empty page, so it
    // is left out of the list entirely while picking.
    val levelAlbums = if (pickMode && pickAlbumIds != null) {
        albums.filter { it.bucketId in pickAlbumIds }
    } else {
        albums
    }

    // Opening an album (or going back up) moves the page in with One UI's album motion.
    val navProgress = remember { androidx.compose.animation.core.Animatable(1f) }
    val navDirection = remember { intArrayOf(1) }
    val lastAlbumKey = remember { arrayOf(currentAlbum?.bucketId) }
    val lastDepth = remember { intArrayOf(breadcrumbs.size) }
    val navSpec = albumNavSpec()
    val latestLoadedKey = rememberUpdatedState(loadedAlbumKey)
    // The album whose page was last animated in. A different current album means a navigation happened;
    // that is known during composition, so the new page is hidden from its very first frame (an effect
    // only runs a frame later, which briefly flashed the new, still empty page fully visible).
    var animatedAlbumKey by remember { mutableStateOf(currentAlbum?.bucketId) }
    val navPending = currentAlbum?.bucketId != animatedAlbumKey
    if (navPending) {
        navDirection[0] = if (breadcrumbs.size >= lastDepth[0] && currentAlbum != null) 1 else -1
    }
    val forcedNavProgress = if (navPending) 0f else null
    val context = LocalContext.current
    val latestMedia = rememberUpdatedState(displayAlbumMedia)
    val latestSubAlbums = rememberUpdatedState(levelAlbums)
    LaunchedEffect(currentAlbum?.bucketId) {
        val key = currentAlbum?.bucketId
        if (key != animatedAlbumKey) {
            navProgress.snapTo(0f)
            lastDepth[0] = breadcrumbs.size
            animatedAlbumKey = key
            if (key != null) {
                // Media and sub-albums load in the background. The page stays hidden until exactly this
                // album's content has arrived, so it never shows empty or with the previous album's content.
                withTimeoutOrNull(700) {
                    snapshotFlow { latestLoadedKey.value == key }.first { it }
                }
                // Then the first screenful of thumbnails and the sub-album covers are loaded into the memory
                // cache, so the page moves in with its images instead of them popping in during the motion.
                // Weak devices skip the burst entirely and mid-range ones decode fewer tiles, so opening
                // an album never queues more work than the page animation can afford.
                val preloadCount = when (graphicsQuality) {
                    com.gallery.app.PerformanceProfile.LOW -> 0
                    com.gallery.app.PerformanceProfile.MEDIUM -> columnCount * 5
                    else -> columnCount * 10
                }
                if (preloadCount > 0) {
                    withTimeoutOrNull(400) {
                        val loader = SingletonImageLoader.get(context)
                        coroutineScope {
                            val thumbnails = latestMedia.value.take(preloadCount).map { item ->
                                async { loader.execute(thumbnailRequest(context, item)) }
                            }
                            val covers = latestSubAlbums.value.take(subColumns * 2).mapNotNull { it.coverUri }.map { uri ->
                                async { loader.execute(albumCoverRequest(context, uri)) }
                            }
                            (thumbnails + covers).awaitAll()
                        }
                    }
                }
            }
            navProgress.animateTo(1f, navSpec)
        }
    }

    // The album list and each open album level keep their own scroll position, so going back from an
    // album lands exactly where the list was left instead of at the top.
    val rootGridState = rememberLazyGridState()
    val albumGridStates = remember { mutableMapOf<Any, androidx.compose.foundation.lazy.grid.LazyGridState>() }
    albumGridStates.keys.retainAll(breadcrumbs.map { it.bucketId }.toSet() + listOfNotNull(currentAlbum?.bucketId))
    val albumGridState = currentAlbum?.let { album ->
        albumGridStates.getOrPut(album.bucketId) { androidx.compose.foundation.lazy.grid.LazyGridState() }
    } ?: rootGridState
    // One UI's big title fades out while the list scrolls instead of sliding under the status bar.
    val headerCollapsePx = with(density) { 220.dp.toPx() }
    val rootHeaderCollapse by remember(rootGridState, headerCollapsePx) {
        androidx.compose.runtime.derivedStateOf {
            if (rootGridState.firstVisibleItemIndex > 0) 1f
            else (rootGridState.firstVisibleItemScrollOffset / headerCollapsePx).coerceIn(0f, 1f)
        }
    }
    // The big album title scrolls away; this compact bar takes over once it is mostly gone.
    val showRootPinnedBar by remember { androidx.compose.runtime.derivedStateOf { rootHeaderCollapse > 0.25f } }
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    // ---- Arranging the album list by dragging ------------------------------------------------------
    // Hold an album, then drag it where it should go: the others make room as it passes, and letting go
    // keeps that order (as "custom order"). Held and released without moving, it opens its menu instead.
    /** The order shown while (and just after) an album is dragged; null otherwise. */
    var arranged by remember { mutableStateOf<List<AlbumItem>?>(null) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    /** The finger, in the grid's coordinates, and where on the tile it took hold. */
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    var dragGrab by remember { mutableStateOf(Offset.Zero) }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    // Keep the dragged order on screen until the view model's list has caught up with it.
    LaunchedEffect(albums) { if (draggedKey == null) arranged = null }
    /** What was typed into the search field, or null while it is closed or still empty. */
    val albumSearchTerm = albumSearchQuery.trim().takeIf { albumSearchOpen && it.isNotBlank() }
    val allowedAlbumIds = pickAlbumIds.takeIf { pickMode }
    val shownAlbums = if (!isInsideAlbum) {
        if (albumSearchTerm != null) {
            // Every album of the phone, nested ones included - a name is searched for wherever it sits,
            // not only among the albums this level happens to show.
            remember(albumSearchTerm, allAlbumsFlat, allowedAlbumIds) {
                allAlbumsFlat
                    .filter { it.name.contains(albumSearchTerm, ignoreCase = true) }
                    .filter { allowedAlbumIds == null || it.bucketId in allowedAlbumIds }
                    .sortedBy { it.name.lowercase() }
            }
        } else {
            (arranged ?: levelAlbums).filter { storageFilter == null || it.storage == storageFilter }
        }
    } else {
        levelAlbums
    }
    val selectedAlbums = shownAlbums.filter { it.bucketId in selectedAlbumIds }
    /** Leaves album selection, forgetting what was ticked. */
    val exitAlbumSelection: () -> Unit = {
        albumSelectMode = false
        selectedAlbumIds = emptySet()
    }
    // A pick that arrives while albums are being ticked must not leave the selection bar over the
    // picker; the picker owns the screen until it returns or is cancelled.
    LaunchedEffect(pickMode) {
        if (pickMode && albumSelectMode) exitAlbumSelection()
    }

    /** Closes the search and forgets what was typed. */
    val closeAlbumSearch: () -> Unit = {
        albumSearchOpen = false
        albumSearchQuery = ""
    }

    // Same long-press/tap race guard as the Bilder grid: the tap that ends a long-press must not
    // immediately toggle the item it just selected.
    var lastLongPressId by remember { mutableStateOf<Long?>(null) }
    var lastLongPressTime by remember { mutableLongStateOf(0L) }
    var isLongPressGestureActive by remember { mutableStateOf(false) }

    // While the fullscreen viewer covers everything, the grid below it is not drawn at all.
    var gridCoveredByViewer by remember { mutableStateOf(false) }

    // Horizontal swipe inside an album: One UI's album drawer (0..1 open).
    val drawerWidthPx = with(density) { 118.dp.toPx() }
    var drawerProgress by remember { mutableFloatStateOf(0f) }
    var swipeJob by remember { mutableStateOf<Job?>(null) }
    // Whether the drawer was open when the current swipe began: a short pull decides either way.
    val drawerWasOpen = remember { booleanArrayOf(false) }
    val swipeEnabled = isInsideAlbum && !isSelectionMode && selectedDetailIndex == null
    if (!isInsideAlbum && drawerProgress != 0f) {
        drawerProgress = 0f
    }

    fun settleDrawer(open: Boolean) {
        swipeJob?.cancel()
        swipeJob = coroutineScope.launch {
            animate(drawerProgress, if (open) 1f else 0f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 520f)) { v, _ ->
                drawerProgress = v
            }
        }
    }

    fun onSwipeStart() {
        swipeJob?.cancel()
        drawerWasOpen[0] = drawerProgress > 0.5f
    }

    fun onSwipeDrag(dx: Float) {
        drawerProgress = (drawerProgress + dx / drawerWidthPx).coerceIn(0f, 1f)
    }

    /**
     * A swipe decides by its direction alone - however short, slow or long it was: to the right opens the
     * drawer, to the left closes it. [netX] is the finger's horizontal travel over the whole swipe; a
     * [cancelled] swipe (second finger) returns to where it started.
     */
    fun onSwipeEnd(netX: Float, cancelled: Boolean) {
        settleDrawer(if (cancelled) drawerWasOpen[0] else netX > 0f)
    }

    BackHandler(enabled = drawerProgress > 0.5f) { settleDrawer(false) }
    // Back closes the search first, rather than leaving the albums altogether.
    BackHandler(enabled = albumSearchOpen) { closeAlbumSearch() }
    // ... and ends the album selection before it leaves the tab.
    BackHandler(enabled = albumSelectMode) { exitAlbumSelection() }

    val openAlbumActions: (AlbumItem, Rect?) -> Unit = { album, anchor ->
        contextAnchor = anchor
        contextMenuAlbum = album
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // On the whole screen - the album page and One UI's drawer - so a swipe to the left closes the
            // drawer wherever it starts. Runs after the children (Main pass): a vertical scroll or a drag
            // selection has consumed the moves by then, so only a horizontal swipe is taken over.
            .pointerInput(swipeEnabled) {
                if (!swipeEnabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var total = Offset.Zero
                    var lastX = down.position.x
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        val multiTouch = event.changes.count { it.pressed } > 1
                        if (change == null || !change.pressed || multiTouch) {
                            if (dragging) {
                                val endX = change?.position?.x ?: lastX
                                onSwipeEnd(netX = endX - down.position.x, cancelled = multiTouch)
                            }
                            break
                        }
                        lastX = change.position.x
                        if (!dragging) {
                            if (change.isConsumed) break
                            total += change.positionChange()
                            if (total.getDistance() > viewConfiguration.touchSlop) {
                                val horizontal = abs(total.x) > abs(total.y)
                                val allowed = total.x > 0f || drawerProgress > 0f
                                if (!horizontal || !allowed) break
                                dragging = true
                                change.consume()
                                onSwipeStart()
                                // Catch up with the finger: the distance moved before the swipe was recognized counts too.
                                onSwipeDrag(total.x)
                                continue
                            }
                        }
                        if (dragging) {
                            val dx = change.positionChange().x
                            change.consume()
                            onSwipeDrag(dx)
                        }
                    }
                }
            }
    ) {
        // Everything of the album page (grid and top bar) moves together with the drawer and the back swipe.
        Box(
            modifier = Modifier
                .fillMaxSize()
                // While the drawer is open, a tap on the album page closes it without opening what it hit. It used
                // to be a full-page tap catcher, which also swallowed scrolling and closed the drawer on release.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (drawerProgress <= 0.01f) return@awaitEachGesture
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                            if (!change.pressed) {
                                if (!moved) {
                                    change.consume()
                                    settleDrawer(false)
                                }
                                break
                            }
                        }
                    }
                }
                .graphicsLayer {
                    translationX = drawerProgress * drawerWidthPx
                }
        ) {
            HazeSource(
                albumsHaze,
                Modifier
                    .fillMaxSize()
                    .albumNavTransition({ navProgress.value }, { navDirection[0] }, forcedNavProgress)
                    .graphicsLayer { alpha = if (gridCoveredByViewer) 0f else 1f }
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isInsideAlbum) columnCount else rootColumns),
                    state = albumGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        // One detector for both pages that decides on every pinch: inside an album it sizes the
                        // photos, on the album list the albums.
                        .detectPinchToZoomGrid(
                            onZoomIn = {
                                if (isInsideAlbum) onZoomIn()
                                else if (rootColumns > 2) onSetAlbumColumns(rootColumns - 1)
                            },
                            onZoomOut = {
                                if (isInsideAlbum) onZoomOut()
                                else if (rootColumns < 5) onSetAlbumColumns(rootColumns + 1)
                            }
                        )
                        .onGloballyPositioned { gridOriginInRoot = it.positionInRoot() }
                        .then(
                            // Holding arranges the list - but not while albums are being ticked, where a
                            // hold would otherwise pick one up mid-selection.
                            if (!isInsideAlbum && albums.isNotEmpty() && !albumSelectMode && albumSearchTerm == null && !pickMode) {
                                Modifier.pointerInput(albums, albumGridState, albumSelectMode) {
                                    val albumKeys = albums.map { it.bucketId }.toSet()
                                    var startPointer = Offset.Zero
                                    var moved = false
                                    fun albumAt(pos: Offset) = albumGridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                        info.key in albumKeys &&
                                            pos.x >= info.offset.x && pos.x <= info.offset.x + info.size.width &&
                                            pos.y >= info.offset.y && pos.y <= info.offset.y + info.size.height
                                    }
                                    fun finish() {
                                        val key = draggedKey ?: return
                                        val order = arranged
                                        if (!moved) {
                                            // Held without moving: the album's menu, as before.
                                            arranged = null
                                            val info = albumGridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
                                            val anchor = info?.let {
                                                Rect(
                                                    gridOriginInRoot + Offset(it.offset.x.toFloat(), it.offset.y.toFloat()),
                                                    androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())
                                                )
                                            }
                                            albums.firstOrNull { it.bucketId == key }?.let { openAlbumActions(it, anchor) }
                                        } else if (order != null) {
                                            onReorderAlbums(order.map { it.bucketId })
                                        }
                                        draggedKey = null
                                    }
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { pos ->
                                            val info = albumAt(pos) ?: return@detectDragGesturesAfterLongPress
                                            draggedKey = info.key as String
                                            arranged = albums
                                            moved = false
                                            startPointer = pos
                                            dragPointer = pos
                                            dragGrab = pos - Offset(info.offset.x.toFloat(), info.offset.y.toFloat())
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDrag = { change, amount ->
                                            val key = draggedKey ?: return@detectDragGesturesAfterLongPress
                                            change.consume()
                                            dragPointer += amount
                                            if (!moved && (dragPointer - startPointer).getDistance() > viewConfiguration.touchSlop) moved = true
                                            if (!moved) return@detectDragGesturesAfterLongPress
                                            // Over another album: take its place; the rest shift along.
                                            val target = albumAt(dragPointer)?.key as? String
                                            val current = arranged ?: return@detectDragGesturesAfterLongPress
                                            if (target != null && target != key) {
                                                val from = current.indexOfFirst { it.bucketId == key }
                                                val to = current.indexOfFirst { it.bucketId == target }
                                                if (from >= 0 && to >= 0) {
                                                    arranged = current.toMutableList().apply { add(to, removeAt(from)) }
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                            // Near the top or bottom edge: scroll the list along.
                                            val edge = 90.dp.toPx()
                                            val height = albumGridState.layoutInfo.viewportSize.height
                                            val scroll = when {
                                                dragPointer.y < edge -> -18f
                                                dragPointer.y > height - edge -> 18f
                                                else -> 0f
                                            }
                                            if (scroll != 0f) coroutineScope.launch { albumGridState.scrollBy(scroll) }
                                        },
                                        onDragEnd = { finish() },
                                        onDragCancel = {
                                            // Not moved yet: the tile took the release as its tap, which cancels the
                                            // drag. That is still a plain hold, so it opens the menu.
                                            if (!moved) {
                                                finish()
                                            } else {
                                                arranged = null
                                                draggedKey = null
                                            }
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (isInsideAlbum && displayAlbumMedia.isNotEmpty()) {
                                Modifier.detectDragSelect(
                                    items = displayAlbumMedia,
                                    gridState = albumGridState,
                                    enabled = !pickMode,
                                    isSelectionMode = { isSelectionMode },
                                    onStartSelection = onStartSelection,
                                    onSetSelection = onSetSelection,
                                    onUpdateSelectedIds = onUpdateSelectedIds,
                                    selectedIds = { selectedIds },
                                    haptic = haptic,
                                    coroutineScope = coroutineScope,
                                    onLongPressRecognized = { id ->
                                        lastLongPressId = id
                                        isLongPressGestureActive = true
                                    },
                                    onLongPressEnded = {
                                        lastLongPressTime = System.currentTimeMillis()
                                        isLongPressGestureActive = false
                                    }
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentPadding = PaddingValues(
                        start = outerPadding,
                        end = outerPadding,
                        top = if (isInsideAlbum || pickMode) statusBarTop + 68.dp else 0.dp,
                        bottom = bottomBarContentPadding(16.dp)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing)
                ) {
                    if (!isInsideAlbum) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "albums_header") {
                            // While the search is open the field takes the header's place, so the albums
                            // below it stay on screen and thin out as the name is typed.
                            if (pickMode) {
                                // The picker bar is pinned above the grid; this item only keeps the
                                // first row below it.
                                Spacer(modifier = Modifier.height(0.dp))
                            } else if (albumSearchOpen) {
                                AlbumSearchBar(
                                    query = albumSearchQuery,
                                    onQueryChange = { albumSearchQuery = it },
                                    onClose = closeAlbumSearch,
                                    hazeState = albumsHaze
                                )
                            } else {
                                LargeHeader(
                                    title = strings.tabAlbums,
                                    collapseFraction = { rootHeaderCollapse }
                                ) {
                                    ThemedIconButton(
                                        icon = Icons.Rounded.Search,
                                        contentDescription = strings.searchAlbums,
                                        onClick = { albumSearchOpen = true },
                                        hazeState = albumsHaze
                                    )
                                    ThemedIconButton(
                                        icon = Icons.Rounded.Add,
                                        contentDescription = strings.newAlbum,
                                        onClick = { showCreateDialog = true },
                                        hazeState = albumsHaze
                                    )
                                    ThemedIconButton(
                                        icon = Icons.Rounded.MoreVert,
                                        contentDescription = strings.options,
                                        onClick = { showMenu = true },
                                        hazeState = albumsHaze,
                                        modifier = Modifier.onGloballyPositioned { menuAnchor = it.boundsInRoot() }
                                    )
                                }
                            }
                        }

                        items(shownAlbums, key = { it.bucketId }) { album ->
                            val dragged = album.bucketId == draggedKey
                            val tileModifier = if (dragged) {
                                // Follows the finger, lifted a little above the others.
                                Modifier
                                    .zIndex(1f)
                                    .graphicsLayer {
                                        val info = albumGridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == album.bucketId }
                                        if (info != null) {
                                            translationX = dragPointer.x - dragGrab.x - info.offset.x
                                            translationY = dragPointer.y - dragGrab.y - info.offset.y
                                        }
                                        scaleX = 1.06f
                                        scaleY = 1.06f
                                    }
                            } else {
                                Modifier.animateItem()
                            }
                            Box(modifier = tileModifier) {
                            AlbumTile(
                                album = album,
                                // The release that ends a hold (picked up to drag) is not a tap: the grid handles it.
                                onClick = {
                                    if (draggedKey != null) return@AlbumTile
                                    if (albumSelectMode) {
                                        selectedAlbumIds = if (album.bucketId in selectedAlbumIds) {
                                            selectedAlbumIds - album.bucketId
                                        } else {
                                            selectedAlbumIds + album.bucketId
                                        }
                                        return@AlbumTile
                                    }
                                    if (albumSearchTerm != null) {
                                        // A hit may sit several folders deep, where tapping through to it is
                                        // not possible from here: it is opened directly, breadcrumbs and all.
                                        closeAlbumSearch()
                                        onJumpToAlbum(album)
                                    } else {
                                        onAlbumClick(album)
                                    }
                                },
                                // Long press is the grid's: it picks the album up to drag (or opens the menu).
                                onLongClick = null,
                                compact = rootColumns >= 4
                            )
                            if (albumSelectMode) {
                                AlbumTick(
                                    ticked = album.bucketId in selectedAlbumIds,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                )
                            }
                            }
                        }

                        if (shownAlbums.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "albums_empty") {
                                Text(
                                    text = if (albumSearchTerm != null) strings.noAlbumsFound(albumSearchTerm) else strings.noAlbums,
                                    color = palette.textMuted,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp)
                                )
                            }
                        }
                    } else {
                        if (breadcrumbs.size > 1) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "breadcrumbs") {
                                Breadcrumbs(
                                    breadcrumbs = breadcrumbs,
                                    onBreadcrumbClick = onBreadcrumbClick,
                                    modifier = Modifier.padding(horizontal = sectionInset, vertical = 4.dp)
                                )
                            }
                        }

                        if (levelAlbums.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "sub_albums_title") {
                                AlbumsSectionTitle(strings.subAlbums, levelAlbums.size, Modifier.padding(horizontal = sectionInset))
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "sub_albums") {
                                Column(
                                    modifier = Modifier.padding(horizontal = sectionInset, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    levelAlbums.chunked(subColumns).forEach { rowAlbums ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(if (subColumns >= 4) 8.dp else 10.dp)
                                        ) {
                                            rowAlbums.forEach { subAlbum ->
                                                AlbumTile(
                                                    album = subAlbum,
                                                    onClick = { onAlbumClick(subAlbum) },
                                                    onLongClick = if (pickMode) null else { anchor -> openAlbumActions(subAlbum, anchor) },
                                                    compact = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(subColumns - rowAlbums.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (displayAlbumMedia.isNotEmpty()) {
                            if (levelAlbums.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "album_media_title") {
                                    AlbumsSectionTitle(strings.media, displayAlbumMedia.size, Modifier.padding(horizontal = sectionInset, vertical = 6.dp))
                                }
                            }
                            items(
                                items = displayAlbumMedia,
                                key = { it.id },
                                contentType = { "media_tile" }
                            ) { item ->
                                MediaGridItem(
                                    item = item,
                                    isFavorite = isFavorite(item.id),
                                    isSelectionMode = isSelectionMode || pickSelectionMode,
                                    isSelected = selectedIds.contains(item.id) ||
                                        (pickSelectionMode && item.id in pickSelectedIds),
                                    onClick = {
                                        val isTrailingClickFromLongPress = item.id == lastLongPressId &&
                                            (isLongPressGestureActive || (System.currentTimeMillis() - lastLongPressTime) < 600)
                                        when {
                                            isTrailingClickFromLongPress -> Unit
                                            pickSelectionMode -> onTogglePick(item)
                                            isSelectionMode -> onToggleSelection(item.id)
                                            else -> onMediaItemClick(item, displayAlbumMedia.indexOfFirst { it.id == item.id })
                                        }
                                    },
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clipToBounds()
                                )
                            }
                        } else if (levelAlbums.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "album_empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 64.dp, horizontal = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(strings.albumEmpty, color = palette.textMuted, fontSize = 16.sp)
                                    if (!pickMode) {
                                        Spacer(modifier = Modifier.height(18.dp))
                                        ThemedButton(
                                            text = strings.createSubAlbum,
                                            icon = Icons.Rounded.CreateNewFolder,
                                            onClick = { showCreateSubDialog = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Albums being ticked: the bar the photos use, and the two things that can be done to several
            // albums at once underneath it.
            if (!isInsideAlbum && albumSelectMode) {
                SelectionTopBar(
                    selectedCount = selectedAlbumIds.size,
                    totalCount = shownAlbums.size,
                    onToggleSelectAll = {
                        selectedAlbumIds = if (selectedAlbumIds.size == shownAlbums.size) {
                            emptySet()
                        } else {
                            shownAlbums.map { it.bucketId }.toSet()
                        }
                    },
                    onClose = exitAlbumSelection,
                    hazeState = albumsHaze,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = bottomBarContentPadding(20.dp)),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemedButton(
                        text = strings.hideSelected,
                        icon = Icons.Rounded.VisibilityOff,
                        onClick = {
                            val picked = selectedAlbums
                            exitAlbumSelection()
                            onHideAlbums(picked)
                        },
                        enabled = selectedAlbumIds.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                    ThemedButton(
                        text = strings.moveSelected,
                        icon = Icons.Rounded.SdCard,
                        onClick = { showMoveAlbumsDialog = true },
                        // Nowhere to move to: no card in the phone, and nothing ticked that sits on one.
                        enabled = selectedAlbumIds.isNotEmpty() &&
                            (isSdCardAvailable || selectedAlbums.any { it.isSdCard }),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Keep album covers and photos from showing through the status bar while scrolling.
            StatusBarScrim(Modifier.align(Alignment.TopCenter))

            if (currentAlbum != null && isSelectionMode) {
                SelectionTopBar(
                    // Set lookup: scanning the album for every selected id was quadratic, which froze the
                    // selection bar after "select all" in albums with thousands of items.
                    selectedCount = remember(albumMedia, selectedIds) {
                        val albumIds = albumMedia.mapTo(HashSet(albumMedia.size)) { it.id }
                        selectedIds.count { it in albumIds }
                    },
                    totalCount = albumMedia.size,
                    onToggleSelectAll = {
                        if (albumMedia.isNotEmpty() && albumMedia.all { selectedIds.contains(it.id) }) onDeselectAll() else onSelectAll()
                    },
                    onClose = onClearSelection,
                    hazeState = albumsHaze,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            } else if (currentAlbum != null) {
                if (pickMode) {
                    PickerTopBar(
                        onCancel = onCancelPick,
                        onBack = { onBreadcrumbClick(breadcrumbs.size - 2) },
                        title = currentAlbum.name,
                        selectedCount = if (pickMultiple) pickSelectedIds.size else 0,
                        showConfirm = pickMultiple,
                        confirmEnabled = pickSelectedIds.isNotEmpty(),
                        onConfirm = onConfirmPick,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                } else ThemedTopBar(
                    title = currentAlbum.name,
                    subtitle = strings.items(albumMedia.size),
                    onBack = { onBreadcrumbClick(breadcrumbs.size - 2) },
                    hazeState = albumsHaze,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .albumNavTransition({ navProgress.value }, { navDirection[0] }, forcedNavProgress)
                ) {
                    ThemedIconButton(
                        icon = Icons.Rounded.CreateNewFolder,
                        contentDescription = strings.newSubAlbum,
                        onClick = { showCreateSubDialog = true },
                        hazeState = albumsHaze
                    )
                    // Grid sizes for the album's photos and its sub-albums.
                    if (albumMedia.isNotEmpty() || albums.isNotEmpty()) {
                        ThemedIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = strings.options,
                            onClick = { showSubAlbumMenu = true },
                            hazeState = albumsHaze,
                            modifier = Modifier.onGloballyPositioned { subAlbumMenuAnchor = it.boundsInRoot() }
                        )
                    }
                }
            } else if (pickMode) {
                // Albums list root: the picker bar stays pinned while the albums scroll under it.
                PickerTopBar(
                    onCancel = onCancelPick,
                    selectedCount = if (pickMultiple) pickSelectedIds.size else 0,
                    showConfirm = pickMultiple,
                    confirmEnabled = pickSelectedIds.isNotEmpty(),
                    onConfirm = onConfirmPick,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            } else if (showRootPinnedBar && !albumSelectMode) {
                // Same compact One UI bar the photos use: the albums title and its tools stay reachable
                // after the large header has scrolled away.
                ThemedTopBar(
                    title = strings.tabAlbums,
                    hazeState = albumsHaze,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer { alpha = ((rootHeaderCollapse - 0.25f) / 0.75f).coerceIn(0f, 1f) }
                ) {
                    ThemedIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = strings.searchAlbums,
                        onClick = { albumSearchOpen = true },
                        hazeState = albumsHaze
                    )
                    ThemedIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = strings.newAlbum,
                        onClick = { showCreateDialog = true },
                        hazeState = albumsHaze
                    )
                    ThemedIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = strings.options,
                        onClick = { showMenu = true },
                        hazeState = albumsHaze,
                        modifier = Modifier.onGloballyPositioned { menuAnchor = it.boundsInRoot() }
                    )
                }
            }
        }

        // One UI: the other albums in a single column at the left edge, revealed by swiping right.
        if (isInsideAlbum && drawerProgress > 0f) {
            AlbumDrawer(
                albums = if (pickMode && pickAlbumIds != null) {
                    rootAlbums.filter { it.bucketId in pickAlbumIds }
                } else {
                    rootAlbums
                },
                currentRootId = breadcrumbs.firstOrNull()?.bucketId,
                widthPx = drawerWidthPx,
                progress = { drawerProgress },
                topOffsetPx = { 0f },
                onAlbumClick = { album ->
                    settleDrawer(false)
                    if (album.bucketId != breadcrumbs.firstOrNull()?.bucketId || breadcrumbs.size > 1) {
                        onOpenRootAlbum(album)
                    }
                }
            )
        }

        // FULLSCREEN OVERLAY: Media Detail Viewer inside Albums
        // Preserves scroll position of album media when returning
        val detailIndexHolder = remember { IntArray(1) }
        selectedDetailIndex?.let { detailIndexHolder[0] = it }
        MediaZoomTransition(
            visible = selectedDetailIndex != null,
            onCoveringChange = { gridCoveredByViewer = it }
        ) {
                MediaDetailScreen(
                    mediaList = displayAlbumMedia,
                    initialIndex = detailIndexHolder[0],
                    onBack = onCloseDetail,
                    onTrashItem = onTrashItem,
                    onDeletePermanently = onDeletePermanently,
                    onRenameItem = onRenameItem,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onPageChanged = onDetailIndexChanged,
                    deleteDirectly = deleteDirectly,
                    pickMode = pickMode,
                    onPickConfirm = onPickItem
                )
        }
    }

    ThemedPopupMenu(
        expanded = showMenu,
        onDismissRequest = { showMenu = false },
        anchorBounds = menuAnchor,
        entries = buildList {
            add(MenuEntry(strings.largerThumbnails, icon = Icons.Rounded.ZoomIn) { if (rootColumns > 2) onSetAlbumColumns(rootColumns - 1) })
            add(MenuEntry(strings.smallerThumbnails, icon = Icons.Rounded.ZoomOut) { if (rootColumns < 5) onSetAlbumColumns(rootColumns + 1) })
            add(MenuEntry(strings.sortAlbums, icon = Icons.AutoMirrored.Rounded.Sort) { showSortMenu = true })
            // Only offered when the albums really are spread over more than one storage.
            if (albums.map { it.storage }.distinct().size > 1 || storageFilter != null) {
                add(MenuEntry(strings.showAlbums, icon = Icons.Rounded.Storage) { showStorageMenu = true })
            }
            add(MenuEntry(strings.hiddenAlbums, icon = Icons.Rounded.VisibilityOff) { showManageHiddenDialog = true })
            add(MenuEntry(strings.settings, icon = Icons.Rounded.Settings) { onOpenSettings() })
        }
    )

    // Which storage's albums the list shows: all, or only those on internal storage / the SD card / USB
    // storage (the ones that actually hold albums). Opened from "Show albums" at the same spot.
    ThemedPopupMenu(
        expanded = showStorageMenu,
        onDismissRequest = { showStorageMenu = false },
        anchorBounds = menuAnchor,
        entries = buildList {
            add(MenuEntry(strings.showAll, checked = storageFilter == null) { onSetStorageFilter(null) })
            val present = albums.map { it.storage }.toSet()
            com.gallery.app.util.StorageKind.entries
                .filter { it in present || it == storageFilter }
                .forEach { kind ->
                    add(
                        MenuEntry(
                            com.gallery.app.ui.i18n.storageLabel(kind),
                            checked = storageFilter == kind
                        ) { onSetStorageFilter(kind) }
                    )
                }
        }
    )

    // The album order, opened from "Sort albums" at the same spot. "Custom" is the order arranged by
    // hand from the albums' own menus; it keeps that arrangement when picked again later.
    ThemedPopupMenu(
        expanded = showSortMenu,
        onDismissRequest = { showSortMenu = false },
        anchorBounds = menuAnchor,
        entries = listOf(
            com.gallery.app.model.AlbumSort.STANDARD to strings.sortStandard,
            com.gallery.app.model.AlbumSort.NAME_ASC to strings.sortNameAsc,
            com.gallery.app.model.AlbumSort.NAME_DESC to strings.sortNameDesc,
            com.gallery.app.model.AlbumSort.MOST_ITEMS to strings.sortMostItems,
            com.gallery.app.model.AlbumSort.CUSTOM to strings.sortCustom
        ).map { (sort, label) ->
            MenuEntry(label, checked = sort == albumSort) { onSetAlbumSort(sort) }
        }
    )

    ThemedPopupMenu(
        expanded = showSubAlbumMenu,
        onDismissRequest = { showSubAlbumMenu = false },
        anchorBounds = subAlbumMenuAnchor,
        entries = buildList {
            // One UI's album ⋮ also starts a selection and creates sub-albums.
            if (isInsideAlbum) {
                if (albumMedia.isNotEmpty()) add(MenuEntry(strings.select) { onEnterSelection() })
                add(MenuEntry(strings.newSubAlbum) { showCreateSubDialog = true })
            }
            if (albumMedia.isNotEmpty()) {
                add(MenuEntry(strings.largerThumbnails, icon = Icons.Rounded.ZoomIn) { onZoomIn() })
                add(MenuEntry(strings.smallerThumbnails, icon = Icons.Rounded.ZoomOut) { onZoomOut() })
            }
            if (albums.isNotEmpty()) {
                add(MenuEntry(strings.largerSubAlbums, icon = Icons.Rounded.ZoomIn) { if (subColumns > 2) onSetSubAlbumColumns(subColumns - 1) })
                add(MenuEntry(strings.smallerSubAlbums, icon = Icons.Rounded.ZoomOut) { if (subColumns < 5) onSetSubAlbumColumns(subColumns + 1) })
            }
            add(MenuEntry(strings.settings, icon = Icons.Rounded.Settings) { onOpenSettings() })
        }
    )

    // Album actions: a popup anchored on the tile.
    contextMenuAlbum?.let { album ->
        val canMigrate = album.isSdCard || isSdCardAvailable
        val migrateLabel = when {
            album.isSdCard -> strings.moveToInternal
            externalKind == com.gallery.app.util.StorageKind.USB -> strings.moveToUsb
            else -> strings.moveToSd
        }
        val migrateIcon = when {
            album.isSdCard -> Icons.Rounded.PhoneAndroid
            externalKind == com.gallery.app.util.StorageKind.USB -> Icons.Rounded.Usb
            else -> Icons.Rounded.SdCard
        }
        // Only the top-level list has an order to arrange (by dragging, or straight to the top from here);
        // sub-albums stay alphabetical.
        val canArrange = !isInsideAlbum
        ThemedPopupMenu(
            expanded = true,
            onDismissRequest = { contextMenuAlbum = null },
            anchorBounds = contextAnchor,
            entries = buildList {
                if (canArrange) {
                    // Selecting albums starts here rather than from a hold, which stays the way to
                    // arrange the list.
                    add(MenuEntry(strings.selectAlbums, icon = Icons.Rounded.Check) {
                        albumSelectMode = true
                        selectedAlbumIds = setOf(album.bucketId)
                    })
                    add(MenuEntry(strings.moveAlbumToTop, icon = Icons.Rounded.VerticalAlignTop) { onMoveAlbum(album, 0, true) })
                }
                add(MenuEntry(strings.rename, icon = Icons.Rounded.Edit) { albumToRename = album })
                if (canMigrate) {
                    add(MenuEntry(migrateLabel, icon = migrateIcon) { albumToMigrate = album })
                }
                add(MenuEntry(strings.hide, icon = Icons.Rounded.VisibilityOff) { albumToHide = album })
                add(MenuEntry(strings.delete, icon = Icons.Rounded.Delete, destructive = true) { albumToDelete = album })
            }
        )
    }

    // Where the ticked albums should go. Only the storage they are not already on is worth offering.
    if (showMoveAlbumsDialog) {
        val anyInternal = selectedAlbums.any { !it.isSdCard }
        val anyExternal = selectedAlbums.any { it.isSdCard }
        ThemedDialog(
            onDismissRequest = { showMoveAlbumsDialog = false },
            title = strings.moveAlbumsTitle,
            message = strings.selectionTitle(selectedAlbumIds.size),
            buttons = buildList {
                add(DialogButton(strings.cancel, DialogButtonStyle.Cancel) { showMoveAlbumsDialog = false })
                if (anyInternal && isSdCardAvailable) {
                    add(
                        DialogButton(
                            if (externalKind == com.gallery.app.util.StorageKind.USB) strings.moveToUsb else strings.moveToSd
                        ) {
                            val picked = selectedAlbums
                            showMoveAlbumsDialog = false
                            exitAlbumSelection()
                            onMigrateAlbums(picked, true)
                        }
                    )
                }
                if (anyExternal) {
                    add(DialogButton(strings.moveToInternal) {
                        val picked = selectedAlbums
                        showMoveAlbumsDialog = false
                        exitAlbumSelection()
                        onMigrateAlbums(picked, false)
                    })
                }
            }
        )
    }

    // Create Root Album Dialog
    if (showCreateDialog) {
        CreateAlbumDialog(
            isSdCardAvailable = isSdCardAvailable,
            externalKind = externalKind,
            freeByStorage = freeByStorage,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, onSdCard ->
                showCreateDialog = false
                onCreateAlbum(name, onSdCard)
            }
        )
    }

    // Create Sub-Album Dialog
    if (showCreateSubDialog && currentAlbum != null) {
        CreateSubAlbumDialog(
            parentAlbum = currentAlbum,
            onDismiss = { showCreateSubDialog = false },
            onCreate = { name ->
                showCreateSubDialog = false
                onCreateSubAlbum(currentAlbum, name)
            }
        )
    }

    albumToHide?.let { album ->
        ThemedDialog(
            onDismissRequest = { albumToHide = null },
            title = strings.hideAlbumTitle,
            message = strings.hideAlbumMessage(album.name),
            buttons = listOf(
                DialogButton(strings.cancel, DialogButtonStyle.Cancel) { albumToHide = null },
                DialogButton(strings.hide, DialogButtonStyle.Primary) {
                    albumToHide = null
                    onHideAlbum(album)
                }
            )
        )
    }

    albumToRename?.let { album ->
        RenameAlbumDialog(
            album = album,
            onDismiss = { albumToRename = null },
            onRename = { newName ->
                albumToRename = null
                onRenameAlbum(album, newName)
            }
        )
    }

    albumToDelete?.let { album ->
        ThemedDialog(
            onDismissRequest = { albumToDelete = null },
            title = strings.deleteAlbumTitle(album.name),
            message = if (album.count > 0) {
                strings.deleteAlbumMessage(album.count)
            } else {
                strings.deleteEmptyAlbumMessage(album.name)
            },
            buttons = listOf(
                DialogButton(strings.cancel, DialogButtonStyle.Cancel) { albumToDelete = null },
                DialogButton(strings.delete, DialogButtonStyle.Destructive) {
                    albumToDelete = null
                    onDeleteAlbum(album)
                }
            )
        )
    }

    albumToMigrate?.let { album ->
        val toSdCard = !album.isSdCard
        val destName = toSdCard
        // What the album takes and what is free where it is going.
        val albumSize by androidx.compose.runtime.produceState(0L, album) { value = albumBytes(album) }
        val targetKind = if (toSdCard) externalKind else com.gallery.app.util.StorageKind.INTERNAL
        val sizeLine = if (albumSize > 0L) {
            "\n\n" + strings.moveSizeInfo(
                com.gallery.app.ui.i18n.readableSize(albumSize),
                com.gallery.app.ui.i18n.storageLabel(targetKind),
                com.gallery.app.ui.i18n.readableSize(freeByStorage[targetKind] ?: 0L)
            )
        } else {
            ""
        }
        ThemedDialog(
            onDismissRequest = { albumToMigrate = null },
            title = strings.changeLocationTitle,
            message = strings.migrateMessage(album.name, album.count, destName) + sizeLine,
            buttons = listOf(
                DialogButton(strings.cancel, DialogButtonStyle.Cancel) { albumToMigrate = null },
                DialogButton(strings.move, DialogButtonStyle.Primary) {
                    albumToMigrate = null
                    onMigrateAlbum(album, toSdCard)
                }
            )
        )
    }

    if (showManageHiddenDialog) {
        ManageHiddenAlbumsSheet(
            hiddenAlbums = hiddenAlbums,
            onDismiss = { showManageHiddenDialog = false },
            onUnhideAlbum = onUnhideAlbum
        )
    }
}

/** One UI's album drawer: every top-level album as a cover with its name, the open one outlined. */
@Composable
private fun AlbumDrawer(
    albums: List<AlbumItem>,
    currentRootId: String?,
    widthPx: Float,
    progress: () -> Float,
    topOffsetPx: () -> Float,
    onAlbumClick: (AlbumItem) -> Unit
) {
    val palette = LocalAppTheme.current.palette
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val widthDp = with(LocalDensity.current) { widthPx.toDp() }
    LazyColumn(
        modifier = Modifier
            .width(widthDp)
            .fillMaxHeight()
            .layout { measurable, constraints ->
                // Shift down (and shorten) by the space the album cover still takes at the top.
                val top = topOffsetPx().toInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = constraints.maxHeight - top))
                layout(placeable.width, constraints.maxHeight) { placeable.place(0, top) }
            }
            .graphicsLayer {
                val p = progress()
                translationX = (p - 1f) * size.width * 0.6f
                alpha = p
            },
        contentPadding = PaddingValues(top = statusBarTop + 16.dp, bottom = bottomBarContentPadding(16.dp), start = 14.dp, end = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(albums.size, key = { albums[it].bucketId }) { index ->
            val album = albums[index]
            val isCurrent = album.bucketId == currentRootId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAlbumClick(album) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceVariant)
                        .then(if (isCurrent) Modifier.border(2.5.dp, palette.accent, RoundedCornerShape(14.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (album.coverUri != null) {
                        AsyncImage(
                            model = album.coverUri,
                            contentDescription = album.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.Folder, null, tint = palette.textMuted, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = album.name,
                    color = if (isCurrent) palette.accent else palette.onBackground,
                    fontSize = 12.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The tick on an album while albums are being selected: filled when it is one of them. */
@Composable
private fun AlbumTick(ticked: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalAppTheme.current.palette
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (ticked) palette.accent else Color.Black.copy(alpha = 0.45f))
            .border(1.5.dp, if (ticked) Color.Transparent else Color.White.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (ticked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = palette.onAccent,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/**
 * The album search, grown out of the header's magnifier and standing where the title was: a filled
 * rounded field. The albums keep their place underneath and thin out as the name is typed.
 *
 * The cross clears what was typed, and closes the search once there is nothing left to clear.
 */
@Composable
private fun AlbumSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val theme = LocalAppTheme.current
    val palette = theme.palette
    val shape = RoundedCornerShape(theme.shapes.cardCornerRadius)
    val focusRequester = remember { FocusRequester() }
    // The field is what the search is for: it takes the cursor as soon as the bar appears.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(54.dp)
            .clip(shape)
            .background(palette.surface)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(21.dp)
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = palette.onBackground, fontSize = 17.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(palette.accent),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                imeAction = androidx.compose.ui.text.input.ImeAction.Search
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
                .focusRequester(focusRequester),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        text = strings.searchAlbumsPlaceholder,
                        color = palette.textMuted,
                        fontSize = 17.sp,
                        maxLines = 1
                    )
                }
                inner()
            }
        )
        ThemedIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = strings.close,
            onClick = { if (query.isEmpty()) onClose() else onQueryChange("") },
            hazeState = hazeState
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTile(
    album: AlbumItem,
    onClick: () -> Unit,
    /** Null where the grid handles the long press itself (the album list, which arranges by dragging). */
    onLongClick: ((Rect?) -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = LocalAppTheme.current.palette
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val interaction = remember { MutableInteractionSource() }
    val countText = buildString {
        append("${album.count}")
        if (album.subAlbumCount > 0) append(strings.subAlbumSuffix(album.subAlbumCount))
    }
    val clickModifier = Modifier
        .onGloballyPositioned { bounds = it.boundsInRoot() }
        .combinedClickable(
            interactionSource = interaction,
            indication = ripple(),
            onClick = onClick,
            onLongClick = onLongClick?.let { handler -> { handler(bounds) } }
        )
    val shape = RoundedCornerShape(if (compact) 14.dp else 22.dp)

    // One UI 8: a large rounded cover with the name and count centred on the photo in white.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickModifier)
    ) {
        AlbumCover(album, shape)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.5f), androidx.compose.ui.geometry.Offset(0f, 1f), 6f)
            Text(
                text = album.name,
                style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = if (compact) 13.sp else 18.sp, fontWeight = FontWeight.Medium, shadow = shadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = countText,
                style = androidx.compose.ui.text.TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = if (compact) 11.sp else 15.sp, shadow = shadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Album cover request with a fixed decode size (sharp enough for the largest tile), so it can be loaded
 * into the memory cache ahead of time under the same key the cover then looks up.
 */
private fun albumCoverRequest(context: android.content.Context, uri: android.net.Uri): ImageRequest =
    ImageRequest.Builder(context)
        .data(uri)
        .size(512)
        .precision(Precision.INEXACT)
        .build()

@Composable
private fun AlbumCover(album: AlbumItem, shape: Shape) {
    val palette = LocalAppTheme.current.palette
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(palette.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (album.coverUri != null) {
            val request = remember(album.coverUri, context) { albumCoverRequest(context, album.coverUri) }
            AsyncImage(
                model = request,
                contentDescription = album.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Rounded.Folder, null, tint = palette.textMuted, modifier = Modifier.size(36.dp))
        }
        if (album.isSdCard) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(4.dp)
            ) {
                Icon(
                    if (album.storage == com.gallery.app.util.StorageKind.USB) Icons.Rounded.Usb else Icons.Rounded.SdCard,
                    com.gallery.app.ui.i18n.storageLabel(album.storage),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumsSectionTitle(text: String, count: Int, modifier: Modifier = Modifier) {
    val palette = LocalAppTheme.current.palette
    Row(modifier = modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, color = palette.onBackground, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Text("$count", color = palette.textMuted, fontSize = 15.sp)
    }
}

@Composable
private fun Breadcrumbs(
    breadcrumbs: List<AlbumItem>,
    onBreadcrumbClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppTheme.current.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val crumbs = listOf(strings.tabAlbums) + breadcrumbs.map { it.name }
        crumbs.forEachIndexed { position, name ->
            val index = position - 1
            val isCurrent = position == crumbs.lastIndex
            if (position > 0) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
            }
            Text(
                text = name,
                color = if (isCurrent) palette.onBackground else palette.textMuted,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isCurrent) { onBreadcrumbClick(index) }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ManageHiddenAlbumsSheet(
    hiddenAlbums: List<AlbumItem>,
    onDismiss: () -> Unit,
    onUnhideAlbum: (String) -> Unit
) {
    val palette = LocalAppTheme.current.palette
    ThemedSheet(onDismissRequest = onDismiss, title = strings.hiddenAlbums) {
        if (hiddenAlbums.isEmpty()) {
            Text(
                text = strings.noHiddenAlbums,
                color = palette.textMuted,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
            ) {
                ThemedCard(inSheet = true) {
                    hiddenAlbums.forEachIndexed { index, album ->
                        if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (album.coverUri != null) {
                                    AsyncImage(
                                        model = album.coverUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Folder, null, tint = palette.textMuted, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album.name, color = palette.onBackground, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(strings.items(album.count), color = palette.textMuted, fontSize = 13.sp)
                            }
                            ThemedIconButton(
                                icon = Icons.Rounded.Visibility,
                                contentDescription = strings.unhide,
                                onClick = { onUnhideAlbum(album.bucketId) },
                                tint = palette.accent,
                                hazeState = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateSubAlbumDialog(
    parentAlbum: AlbumItem,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var subAlbumName by remember { mutableStateOf("") }
    val location = if (parentAlbum.isSdCard) com.gallery.app.ui.i18n.storageLabel(parentAlbum.storage) else strings.internal
    ThemedDialog(
        onDismissRequest = onDismiss,
        title = strings.newSubAlbum,
        message = strings.inAlbum(parentAlbum.name, location),
        buttons = listOf(
            DialogButton(strings.cancel, DialogButtonStyle.Cancel, onClick = onDismiss),
            DialogButton(strings.create, DialogButtonStyle.Primary, enabled = subAlbumName.isNotBlank()) {
                if (subAlbumName.isNotBlank()) onCreate(subAlbumName.trim())
            }
        )
    ) {
        ThemedTextField(
            value = subAlbumName,
            onValueChange = { subAlbumName = it },
            placeholder = strings.subAlbumName,
            autoFocus = true
        )
    }
}

@Composable
fun CreateAlbumDialog(
    isSdCardAvailable: Boolean,
    externalKind: com.gallery.app.util.StorageKind = com.gallery.app.util.StorageKind.SD_CARD,
    freeByStorage: Map<com.gallery.app.util.StorageKind, Long> = emptyMap(),
    onDismiss: () -> Unit,
    onCreate: (String, Boolean) -> Unit
) {
    var albumName by remember { mutableStateOf("") }
    var onSdCard by remember { mutableStateOf(false) }

    ThemedDialog(
        onDismissRequest = onDismiss,
        title = strings.newAlbum,
        buttons = listOf(
            DialogButton(strings.cancel, DialogButtonStyle.Cancel, onClick = onDismiss),
            DialogButton(strings.create, DialogButtonStyle.Primary, enabled = albumName.isNotBlank()) {
                if (albumName.isNotBlank()) onCreate(albumName.trim(), onSdCard)
            }
        )
    ) {
        ThemedTextField(
            value = albumName,
            onValueChange = { albumName = it },
            placeholder = strings.albumName,
            autoFocus = true
        )
        Spacer(modifier = Modifier.height(14.dp))
        StorageOption(
            title = strings.internalStorage,
            subtitle = listOfNotNull(
                "Pictures/${albumName.ifBlank { "…" }}",
                freeByStorage[com.gallery.app.util.StorageKind.INTERNAL]?.let { strings.freeSpace(com.gallery.app.ui.i18n.readableSize(it)) }
            ).joinToString("  ·  "),
            selected = !onSdCard,
            enabled = true
        ) { onSdCard = false }
        StorageOption(
            title = if (isSdCardAvailable) com.gallery.app.ui.i18n.storageLabel(externalKind) else strings.sdCardUnavailable,
            subtitle = listOfNotNull(
                strings.externalStorage,
                freeByStorage[externalKind]?.let { strings.freeSpace(com.gallery.app.ui.i18n.readableSize(it)) }
            ).joinToString("  ·  "),
            selected = onSdCard,
            enabled = isSdCardAvailable
        ) { onSdCard = true }
    }
}

@Composable
private fun StorageOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppTheme.current.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) palette.onBackground else palette.textMuted,
                fontSize = 16.sp
            )
            Text(text = subtitle, color = palette.textMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.width(12.dp))
        ThemedRadioIndicator(selected = selected)
    }
}

@Composable
private fun RenameAlbumDialog(
    album: AlbumItem,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(album.name) }
    val valid = newName.isNotBlank() && newName.trim() != album.name
    ThemedDialog(
        onDismissRequest = onDismiss,
        title = strings.renameAlbum,
        buttons = listOf(
            DialogButton(strings.cancel, DialogButtonStyle.Cancel, onClick = onDismiss),
            DialogButton(strings.rename, DialogButtonStyle.Primary, enabled = valid) {
                if (valid) onRename(newName.trim())
            }
        )
    ) {
        ThemedTextField(
            value = newName,
            onValueChange = { newName = it },
            placeholder = strings.newAlbumName,
            autoFocus = true,
            maxLines = 3
        )
    }
}
