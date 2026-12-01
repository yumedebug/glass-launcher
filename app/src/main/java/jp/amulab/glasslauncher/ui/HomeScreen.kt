package jp.amulab.glasslauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import jp.amulab.glasslauncher.model.DOCK_PAGE
import jp.amulab.glasslauncher.model.HOME_PAGE_COUNT
import jp.amulab.glasslauncher.model.LauncherEvent
import jp.amulab.glasslauncher.ui.components.GlassSurface
import jp.amulab.glasslauncher.ui.components.PageDots
import jp.amulab.glasslauncher.ui.components.WallpaperBackdrop
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Ink
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.ui.theme.WarmWhite
import jp.amulab.glasslauncher.util.launchApp
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: LauncherViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val placements by viewModel.placements.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val wallpaper by viewModel.wallpaper.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val media by viewModel.media.collectAsStateWithLifecycle()

    var editMode by rememberSaveable { mutableStateOf(false) }
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    var addTarget by remember { mutableStateOf<AddTarget?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageNonce by remember { mutableIntStateOf(0) }
    val editorDragging = remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { HOME_PAGE_COUNT })
    val appsMap = remember(apps) { apps.associateBy { it.packageName } }
    val wallpaperImage = remember(wallpaper) { wallpaper?.asImageBitmap() }
    val accent = Color(settings.accentColor)
    val folder = placements.firstOrNull { it.id == openFolderId && it.isFolder }
    val dockItems = placements.filter { it.isDock }.sortedBy { it.column }
    val currentPage = pagerState.currentPage
    val currentEdit = rememberUpdatedState(editMode)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LauncherEvent.FolderCreated -> renameFolderId = event.placementId
                is LauncherEvent.Message -> {
                    message = event.text
                    messageNonce++
                }
            }
        }
    }

    LaunchedEffect(messageNonce) {
        if (message != null) {
            delay(2800)
            message = null
        }
    }

    LaunchedEffect(placements, openFolderId) {
        if (openFolderId != null && placements.none { it.id == openFolderId && it.isFolder }) {
            openFolderId = null
        }
    }

    BackHandler(enabled = editMode) { editMode = false }
    BackHandler(enabled = folder != null) { openFolderId = null }

    val density = LocalDensity.current
    val swipeThreshold = with(density) { 72.dp.toPx() }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(openFolderId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var total = 0f
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        total += change.position.y - change.previousPosition.y
                        if (!fired &&
                            openFolderId == null &&
                            !currentEdit.value &&
                            !editorDragging.value &&
                            total < -swipeThreshold
                        ) {
                            fired = true
                            onOpenDrawer()
                        }
                    }
                }
            }
    ) {
        WallpaperBackdrop(wallpaperImage, editMode)

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 12.dp)
        ) {
            HomeTopBar(
                editMode = editMode,
                page = currentPage,
                onDone = { editMode = false },
                onAdd = { addTarget = AddTarget(currentPage, null) },
                onSettings = {
                    editMode = false
                    onOpenSettings()
                },
                accent = accent
            )

            Box(Modifier.weight(1f).fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    key = { it }
                ) { pageIndex ->
                    PageGrid(
                        page = pageIndex,
                        items = placements.filter { it.page == pageIndex },
                        settings = settings,
                        apps = appsMap,
                        weather = weather,
                        media = media,
                        editMode = editMode,
                        onEnterEdit = { editMode = true },
                        onLaunch = { packageName -> launchApp(context, packageName) },
                        onOpenFolder = { id -> openFolderId = id },
                        onToggleMedia = { viewModel.togglePlayPause() },
                        onCommitDrop = { id, targetPage, column, row, folderTargetId ->
                            viewModel.commitDrop(
                                id,
                                targetPage,
                                column,
                                row,
                                folderTargetId
                            )
                        },
                        onDelete = { id -> viewModel.delete(id) },
                        onResize = { id, columns, rows -> viewModel.resize(id, columns, rows) },
                        onDragActive = { editorDragging.value = it }
                    )
                }

                if (editMode) {
                    DeleteZone(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().height(24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PageDots(count = HOME_PAGE_COUNT, current = currentPage, accent = accent)
            }

            Box(Modifier.fillMaxWidth().height(88.dp)) {
                DockBar(
                    items = dockItems,
                    settings = settings,
                    apps = appsMap,
                    weather = weather,
                    media = media,
                    editMode = editMode,
                    onToggleMedia = { viewModel.togglePlayPause() },
                    onEnterEdit = { editMode = true },
                    onLaunch = { packageName -> launchApp(context, packageName) },
                    onOpenFolder = { id -> openFolderId = id },
                    onEmptySlotClick = { slot -> addTarget = AddTarget(DOCK_PAGE, slot) },
                    onCommitDrop = { id, targetPage, column, row, folderTargetId ->
                        viewModel.commitDrop(id, targetPage, column, row, folderTargetId)
                    },
                    onDelete = { id -> viewModel.delete(id) },
                    onDragActive = { editorDragging.value = it }
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        val shownMessage = message
        if (shownMessage != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 116.dp)
                    .zIndex(5f)
            ) {
                GlassSurface(
                    modifier = Modifier.widthIn(max = 330.dp),
                    cornerRadius = 18f,
                    opacity = 0.84f
                ) {
                    Text(
                        text = shownMessage,
                        color = WarmWhite,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        folder?.let { current ->
            FolderOverlay(
                folder = current,
                apps = appsMap,
                settings = settings,
                onDismiss = { openFolderId = null },
                onLaunch = { packageName -> launchApp(context, packageName) },
                onRename = { renameFolderId = current.id },
                onTakeOut = { folderId, packageName ->
                    viewModel.takeOutOfFolder(folderId, packageName)
                    openFolderId = null
                }
            )
        }
    }

    addTarget?.let { target ->
        AddSheet(
            target = target,
            apps = apps,
            settings = settings,
            onDismiss = { addTarget = null },
            onAddWidget = { type ->
                viewModel.addWidget(type, target.page)
                addTarget = null
            },
            onAddApp = { packageName ->
                viewModel.addApp(packageName, target.page, target.dockSlot)
                addTarget = null
            }
        )
    }

    renameFolderId?.let { id ->
        val initial = placements.firstOrNull { it.id == id }?.folderName.orEmpty()
        FolderNameDialog(
            initialName = initial,
            onDismiss = { renameFolderId = null },
            onSave = { name ->
                viewModel.renameFolder(id, name)
                renameFolderId = null
            }
        )
    }
}

@Composable
private fun HomeTopBar(
    editMode: Boolean,
    page: Int,
    onDone: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    accent: Color
) {
    if (editMode) {
        Box(
            Modifier.fillMaxWidth().height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                cornerRadius = 22f,
                opacity = 0.62f
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "編 集",
                        color = GoldSoft,
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 3.sp,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    ToolbarIcon(Icons.Rounded.Add, "追加", onAdd)
                    ToolbarIcon(Icons.Rounded.Settings, "設定", onSettings)
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent)
                            .clickable(onClick = onDone)
                            .padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "完了",
                            color = Ink,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "◆", color = Gold, fontSize = 9.sp)
            Spacer(Modifier.width(7.dp))
            Text(
                text = "GLASS",
                color = WarmWhite.copy(alpha = 0.82f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = (page + 1).toString().padStart(2, '0') +
                    " / " + HOME_PAGE_COUNT.toString().padStart(2, '0'),
                color = Muted,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
private fun ToolbarIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = WarmWhite.copy(alpha = 0.78f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DeleteZone(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .width(198.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xCC3B1210))
            .border(1.dp, Color(0xFFE37A72).copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = Color(0xFFFFB4AE),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "ホームから削除",
            color = Color(0xFFFFD0CB),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun FolderNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = { onSave(name) },
        containerColor = Color(0xFF15130F),
        titleContentColor = WarmWhite,
        textContentColor = Muted,
        title = {
            Text(
                text = "フォルダ名",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("名前（任意）") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) {
                Text("保存", color = GoldSoft)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("スキップ", color = Muted)
            }
        }
    )
}
