package jp.amulab.glasslauncher.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import jp.amulab.glasslauncher.data.AppCatalog
import jp.amulab.glasslauncher.data.LauncherDatabase
import jp.amulab.glasslauncher.data.MediaRepository
import jp.amulab.glasslauncher.data.PlacementRepository
import jp.amulab.glasslauncher.data.SettingsRepository
import jp.amulab.glasslauncher.data.WallpaperRepository
import jp.amulab.glasslauncher.data.WeatherRepository
import jp.amulab.glasslauncher.model.AppEntry
import jp.amulab.glasslauncher.model.CellRect
import jp.amulab.glasslauncher.model.DOCK_PAGE
import jp.amulab.glasslauncher.model.DOCK_SLOTS
import jp.amulab.glasslauncher.model.GRID_COLUMNS
import jp.amulab.glasslauncher.model.GRID_ROWS
import jp.amulab.glasslauncher.model.HOME_PAGE_COUNT
import jp.amulab.glasslauncher.model.LauncherEvent
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.MediaData
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.PlacementType
import jp.amulab.glasslauncher.model.WeatherData
import jp.amulab.glasslauncher.util.findFreeCell
import jp.amulab.glasslauncher.util.findFreeCellAcrossPages
import jp.amulab.glasslauncher.util.fitsOnPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val placementRepository = PlacementRepository(
        LauncherDatabase.get(application).placementDao()
    )
    private val settingsRepository = SettingsRepository(application)
    private val appCatalog = AppCatalog(application)
    private val wallpaperRepository = WallpaperRepository(application)
    private val weatherRepository = WeatherRepository(application)
    private val mediaRepository = MediaRepository(application)
    private val mutationMutex = Mutex()

    val placements = placementRepository.placements.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val settings = settingsRepository.settings

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps = _apps.asStateFlow()

    private val _wallpaper = MutableStateFlow<Bitmap?>(null)
    val wallpaper = _wallpaper.asStateFlow()

    private val _weather = MutableStateFlow(weatherRepository.cached())
    val weather = _weather.asStateFlow()

    val media: kotlinx.coroutines.flow.StateFlow<MediaData> = mediaRepository.state

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { appCatalog.loadApps() }
            _apps.value = loaded
            seedIfNeeded(loaded)
        }
        viewModelScope.launch {
            loadWallpaper(settingsRepository.current.blurRadius)
        }
        viewModelScope.launch {
            refreshWeatherInternal(force = false)
        }
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.blurRadius }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { radius ->
                    delay(180)
                    loadWallpaper(radius)
                }
        }
        viewModelScope.launch {
            while (isActive) {
                mediaRepository.refresh()
                delay(15_000)
            }
        }
    }

    fun refreshAll() {
        refreshApps()
        refreshWeather(force = false)
        mediaRepository.refresh()
        refreshWallpaper()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _apps.value = withContext(Dispatchers.IO) { appCatalog.loadApps() }
        }
    }

    fun refreshWallpaper() {
        viewModelScope.launch {
            loadWallpaper(settingsRepository.current.blurRadius)
        }
    }

    private suspend fun loadWallpaper(radius: Int) {
        val bitmap = wallpaperRepository.load(radius)
        _wallpaper.value = bitmap
    }

    fun refreshWeather(force: Boolean = false) {
        viewModelScope.launch { refreshWeatherInternal(force) }
    }

    private suspend fun refreshWeatherInternal(force: Boolean) {
        val cached = _weather.value
        if (!force && cached != null && System.currentTimeMillis() - cached.fetchedAt < 30 * 60 * 1000L) {
            return
        }
        weatherRepository.refresh()?.let { _weather.value = it }
    }

    fun togglePlayPause() {
        mediaRepository.togglePlayPause()
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        settingsRepository.update(transform)
    }

    fun addWidget(type: PlacementType, page: Int) {
        if (!type.isWidget || page !in 0 until HOME_PAGE_COUNT) return
        viewModelScope.launch {
            mutationMutex.withLock {
                val all = placementRepository.all()
                val (columns, rows) = standardSpan(type)
                val cell = findFreeCell(all, page, columns, rows)
                if (cell == null) {
                    _events.tryEmit(LauncherEvent.Message("このページに空きがありません"))
                    return@withLock
                }
                placementRepository.save(
                    Placement(
                        id = UUID.randomUUID().toString(),
                        type = type,
                        page = page,
                        column = cell.first,
                        row = cell.second,
                        columnSpan = columns,
                        rowSpan = rows
                    )
                )
            }
        }
    }

    fun addApp(packageName: String, page: Int, dockSlot: Int? = null) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val all = placementRepository.all()
                if (dockSlot != null) {
                    addAppToDock(all, packageName, dockSlot)
                } else {
                    if (page !in 0 until HOME_PAGE_COUNT) return@withLock
                    val cell = findFreeCell(all, page, 2, 2)
                    if (cell == null) {
                        _events.tryEmit(LauncherEvent.Message("このページに空きがありません"))
                        return@withLock
                    }
                    placementRepository.save(
                        Placement(
                            id = UUID.randomUUID().toString(),
                            type = PlacementType.APP,
                            page = page,
                            column = cell.first,
                            row = cell.second,
                            columnSpan = 2,
                            rowSpan = 2,
                            packageName = packageName
                        )
                    )
                }
            }
        }
    }

    private suspend fun addAppToDock(all: List<Placement>, packageName: String, preferredSlot: Int) {
        val dockItems = all.filter { it.isDock }
        val appCount = dockItems.count { it.isApp }
        if (appCount >= 5) {
            _events.tryEmit(LauncherEvent.Message("ドックのアプリ枠は5つまでです"))
            return
        }
        if (dockItems.size >= DOCK_SLOTS) {
            _events.tryEmit(LauncherEvent.Message("ドックがいっぱいです"))
            return
        }
        val occupied = dockItems.map { it.column }.toSet()
        val slot = when {
            preferredSlot in 0 until DOCK_SLOTS && preferredSlot !in occupied -> preferredSlot
            else -> (0 until DOCK_SLOTS).firstOrNull { it !in occupied }
        }
        if (slot == null) {
            _events.tryEmit(LauncherEvent.Message("ドックがいっぱいです"))
            return
        }
        placementRepository.save(
            Placement(
                id = UUID.randomUUID().toString(),
                type = PlacementType.APP,
                page = DOCK_PAGE,
                column = slot,
                row = 0,
                columnSpan = 1,
                rowSpan = 1,
                packageName = packageName
            )
        )
    }

    fun commitDrop(
        id: String,
        page: Int,
        column: Int,
        row: Int,
        folderTargetId: String? = null
    ) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val all = placementRepository.all()
                val dragged = all.firstOrNull { it.id == id } ?: return@withLock
                val target = folderTargetId?.let { targetId -> all.firstOrNull { it.id == targetId } }

                if (target != null && dragged.isApp) {
                    if (target.isFolder) {
                        addDraggedAppToFolder(dragged, target)
                        return@withLock
                    }
                    if (target.isApp) {
                        if (target.isDock && all.count { it.isDock && it.isFolder } >= 1) {
                            _events.tryEmit(LauncherEvent.Message("ドックのフォルダは1つまでです"))
                            return@withLock
                        }
                        createFolder(dragged, target)
                        return@withLock
                    }
                }

                val candidate = CellRect(column, row, dragged.columnSpan, dragged.rowSpan)
                val pageItems = all.filter { it.page == page && it.id != dragged.id }
                if (!fitsOnPage(pageItems, candidate)) {
                    _events.tryEmit(LauncherEvent.Message("ほかのアイテムと重なっています"))
                    return@withLock
                }
                if (page != DOCK_PAGE && (column < 0 || row < 0 || column + dragged.columnSpan > GRID_COLUMNS || row + dragged.rowSpan > GRID_ROWS)) {
                    return@withLock
                }
                placementRepository.save(
                    dragged.copy(page = page, column = column, row = row)
                )
            }
        }
    }

    private suspend fun createFolder(dragged: Placement, target: Placement) {
        val packages = buildList {
            target.packageName?.let { add(it) }
            dragged.packageName?.let { if (it !in this) add(it) }
        }
        if (packages.isEmpty()) return
        val folder = Placement(
            id = UUID.randomUUID().toString(),
            type = PlacementType.FOLDER,
            page = target.page,
            column = target.column,
            row = target.row,
            columnSpan = target.columnSpan,
            rowSpan = target.rowSpan,
            folderApps = packages,
            folderName = ""
        )
        placementRepository.delete(dragged.id)
        placementRepository.delete(target.id)
        placementRepository.save(folder)
        _events.tryEmit(LauncherEvent.FolderCreated(folder.id))
    }

    private suspend fun addDraggedAppToFolder(dragged: Placement, folder: Placement) {
        val packageName = dragged.packageName ?: return
        val nextApps = if (packageName in folder.folderApps) {
            folder.folderApps
        } else {
            folder.folderApps + packageName
        }
        placementRepository.save(folder.copy(folderApps = nextApps))
        placementRepository.delete(dragged.id)
        _events.tryEmit(LauncherEvent.Message("フォルダに追加しました"))
    }

    fun moveAppBetweenContainers(id: String, page: Int, column: Int, row: Int) {
        commitDrop(id, page, column, row)
    }

    fun resize(id: String, columns: Int, rows: Int) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val all = placementRepository.all()
                val item = all.firstOrNull { it.id == id } ?: return@withLock
                if (!item.type.isResizable) return@withLock
                val min = if (item.type == PlacementType.CLOCK) 3 else 2
                if (columns < min || rows < min) return@withLock
                val candidate = CellRect(item.column, item.row, columns, rows)
                val pageItems = all.filter { it.page == item.page && it.id != id }
                if (!fitsOnPage(pageItems, candidate)) {
                    _events.tryEmit(LauncherEvent.Message("ほかのアイテムと重なっています"))
                    return@withLock
                }
                placementRepository.save(item.copy(columnSpan = columns, rowSpan = rows))
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                placementRepository.delete(id)
            }
        }
    }

    fun renameFolder(id: String, name: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val folder = placementRepository.all().firstOrNull { it.id == id } ?: return@withLock
                placementRepository.save(folder.copy(folderName = name.trim()))
            }
        }
    }

    fun takeOutOfFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val all = placementRepository.all()
                val folder = all.firstOrNull { it.id == folderId && it.isFolder } ?: return@withLock
                if (packageName !in folder.folderApps) return@withLock
                val remaining = folder.folderApps - packageName
                val extractedPage: Int
                val extractedColumn: Int
                val extractedRow: Int
                if (remaining.isEmpty() && !folder.isDock) {
                    // The folder disappears: reuse its 2x2 cell for the last app.
                    extractedPage = folder.page
                    extractedColumn = folder.column
                    extractedRow = folder.row
                } else {
                    val free = findFreeCellAcrossPages(all, HOME_PAGE_COUNT, 2, 2)
                    if (free == null) {
                        _events.tryEmit(LauncherEvent.Message("ホームに空きがありません"))
                        return@withLock
                    }
                    extractedPage = free.first
                    extractedColumn = free.second
                    extractedRow = free.third
                }
                if (remaining.isNotEmpty()) {
                    placementRepository.save(folder.copy(folderApps = remaining))
                }
                placementRepository.save(
                    Placement(
                        id = UUID.randomUUID().toString(),
                        type = PlacementType.APP,
                        page = extractedPage,
                        column = extractedColumn,
                        row = extractedRow,
                        columnSpan = 2,
                        rowSpan = 2,
                        packageName = packageName
                    )
                )
                if (remaining.isEmpty()) {
                    placementRepository.delete(folder.id)
                    _events.tryEmit(LauncherEvent.Message("フォルダを削除し、アプリをホームに戻しました"))
                } else {
                    _events.tryEmit(LauncherEvent.Message("ホームに取り出しました"))
                }
            }
        }
    }

    private fun standardSpan(type: PlacementType): Pair<Int, Int> = when (type) {
        PlacementType.CLOCK -> 4 to 4
        PlacementType.DATE -> 4 to 2
        PlacementType.BATTERY -> 4 to 2
        PlacementType.WEATHER -> 4 to 2
        PlacementType.MUSIC -> 4 to 4
        PlacementType.APP, PlacementType.FOLDER -> 2 to 2
    }

    private suspend fun seedIfNeeded(apps: List<AppEntry>) {
        mutationMutex.withLock {
            val count = placementRepository.count()
            if (count > 0) {
                settingsRepository.seeded = true
                return@withLock
            }
            if (settingsRepository.seeded) return@withLock

            val placements = mutableListOf<Placement>()
            fun widget(type: PlacementType, column: Int, row: Int, columns: Int, rows: Int) {
                placements += Placement(
                    id = UUID.randomUUID().toString(),
                    type = type,
                    page = 0,
                    column = column,
                    row = row,
                    columnSpan = columns,
                    rowSpan = rows
                )
            }

            widget(PlacementType.CLOCK, 2, 0, 4, 4)
            widget(PlacementType.DATE, 2, 4, 4, 2)
            widget(PlacementType.BATTERY, 2, 6, 4, 2)
            widget(PlacementType.WEATHER, 2, 8, 4, 2)
            widget(PlacementType.MUSIC, 2, 10, 4, 4)

            val ordered = orderPreferredApps(apps)
            val dockApps = ordered.take(4)
            dockApps.forEachIndexed { index, entry ->
                placements += Placement(
                    id = UUID.randomUUID().toString(),
                    type = PlacementType.APP,
                    page = DOCK_PAGE,
                    column = index,
                    row = 0,
                    columnSpan = 1,
                    rowSpan = 1,
                    packageName = entry.packageName
                )
            }

            val homeApps = ordered.drop(dockApps.size).take(6)
            val positions = listOf(
                0 to 0, 6 to 0,
                0 to 2, 6 to 2,
                0 to 4, 6 to 4
            )
            homeApps.forEachIndexed { index, entry ->
                val position = positions[index]
                placements += Placement(
                    id = UUID.randomUUID().toString(),
                    type = PlacementType.APP,
                    page = 0,
                    column = position.first,
                    row = position.second,
                    columnSpan = 2,
                    rowSpan = 2,
                    packageName = entry.packageName
                )
            }

            placementRepository.saveAll(placements)
            settingsRepository.seeded = true
        }
    }

    private fun orderPreferredApps(apps: List<AppEntry>): List<AppEntry> {
        val preferred = listOf(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.chrome",
            "com.google.android.GoogleCamera",
            "com.google.android.apps.photos",
            "com.google.android.youtube",
            "com.google.android.apps.maps",
            "com.android.settings",
            "com.spotify.music",
            "com.google.android.apps.youtube.music"
        )
        val byPackage = apps.associateBy { it.packageName }
        val result = mutableListOf<AppEntry>()
        preferred.forEach { packageName -> byPackage[packageName]?.let { result += it } }
        apps.forEach { if (it !in result) result += it }
        return result
    }

    override fun onCleared() {
        mediaRepository.release()
        super.onCleared()
    }
}
