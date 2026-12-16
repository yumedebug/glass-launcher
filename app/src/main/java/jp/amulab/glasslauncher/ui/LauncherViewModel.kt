package jp.amulab.glasslauncher.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import jp.amulab.glasslauncher.data.AppCatalog
import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.data.LayoutData
import jp.amulab.glasslauncher.data.PlacementOps
import jp.amulab.glasslauncher.data.PlacementRepository
import jp.amulab.glasslauncher.data.SettingsRepository
import jp.amulab.glasslauncher.model.AppInfo
import jp.amulab.glasslauncher.model.AppRef
import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.model.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 追加シートの対象。 */
sealed interface AddTarget {
    data class Home(val page: Int) : AddTarget
    data object Dock : AddTarget
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val placementRepository = PlacementRepository(application)
    private val settingsRepository = SettingsRepository(application)

    val items = mutableStateListOf<LauncherItem>()
    var pageCount by mutableIntStateOf(1)
        private set
    var apps by mutableStateOf<List<AppInfo>>(emptyList())
        private set
    var settings by mutableStateOf(settingsRepository.load())
        private set
    var loaded by mutableStateOf(false)
        private set

    var editMode by mutableStateOf(false)
    var currentPage by mutableIntStateOf(0)
    var drawerOpen by mutableStateOf(false)
    var settingsOpen by mutableStateOf(false)
    var addTarget by mutableStateOf<AddTarget?>(null)
    var openFolderId by mutableStateOf<String?>(null)
    /** ホームキーで戻ってきた回数。ページを0に戻す合図に使う。 */
    var homePressCount by mutableIntStateOf(0)
        private set

    init {
        viewModelScope.launch {
            val loadedApps = withContext(Dispatchers.IO) {
                AppCatalog.loadApps(application)
            }
            apps = loadedApps
            val saved = withContext(Dispatchers.IO) { placementRepository.load() }
            val layout = saved ?: placementRepository.defaultLayout(loadedApps)
            items.clear()
            items.addAll(layout.items)
            pageCount = layout.pageCount.coerceAtLeast(1)
            loaded = true
            if (saved == null) save()
        }
    }

    fun reloadApps() {
        viewModelScope.launch {
            apps = withContext(Dispatchers.IO) {
                AppCatalog.loadApps(getApplication())
            }
        }
    }

    fun onHomePressed() {
        homePressCount++
        editMode = false
        drawerOpen = false
        settingsOpen = false
        addTarget = null
        openFolderId = null
    }

    fun pageItems(page: Int): List<LauncherItem> = items.filter { it.page == page }

    fun dockItems(): List<LauncherItem> =
        items.filter { it.page == Grid.DOCK_PAGE }.sortedBy { it.col }

    fun itemById(id: String?): LauncherItem? = items.firstOrNull { it.id == id }

    fun appLabel(ref: AppRef): String =
        apps.firstOrNull { it.ref.key == ref.key }?.label ?: ref.pkg

    // ---- 配置変更 (すべて PlacementOps 経由で保存まで行う) ----

    private fun apply(next: List<LauncherItem>?) {
        if (next == null) return
        items.clear()
        items.addAll(next)
        save()
    }

    private fun save() {
        val snapshot = LayoutData(items.toList(), pageCount)
        viewModelScope.launch(Dispatchers.IO) {
            placementRepository.save(snapshot)
        }
    }

    fun drop(itemId: String, col: Int, row: Int): PlacementOps.DropOutcome {
        val (next, outcome) = PlacementOps.drop(items.toList(), itemId, col, row)
        if (outcome != PlacementOps.DropOutcome.REJECTED) apply(next)
        return outcome
    }

    fun resize(itemId: String, spanX: Int, spanY: Int): Boolean {
        val next = PlacementOps.resize(items.toList(), itemId, spanX, spanY)
        apply(next)
        return next != null
    }

    fun remove(itemId: String) {
        if (openFolderId == itemId) openFolderId = null
        apply(PlacementOps.remove(items.toList(), itemId))
    }

    fun addWidget(type: ItemType, page: Int): Boolean {
        val (sx, sy) = Grid.defaultSpan(type)
        val next = PlacementOps.add(
            items.toList(),
            LauncherItem(type = type, page = page, col = 0, row = 0, spanX = sx, spanY = sy),
        )
        apply(next)
        return next != null
    }

    fun addApp(ref: AppRef, target: AddTarget): Boolean {
        val page = when (target) {
            is AddTarget.Home -> target.page
            AddTarget.Dock -> Grid.DOCK_PAGE
        }
        val next = PlacementOps.add(
            items.toList(),
            LauncherItem(
                type = ItemType.APP, page = page, col = 0, row = 0,
                spanX = 2, spanY = 2, app = ref,
            ),
        )
        apply(next)
        return next != null
    }

    fun moveToDock(itemId: String): Boolean {
        val next = PlacementOps.moveToDock(items.toList(), itemId)
        apply(next)
        return next != null
    }

    fun moveDockToHome(itemId: String, page: Int): Boolean {
        val next = PlacementOps.moveDockToHome(items.toList(), itemId, page)
        apply(next)
        return next != null
    }

    fun reorderDock(itemId: String, delta: Int) {
        apply(PlacementOps.reorderDock(items.toList(), itemId, delta))
    }

    fun takeOutOfFolder(folderId: String, ref: AppRef): Boolean {
        val next = PlacementOps.takeOutOfFolder(items.toList(), folderId, ref)
        apply(next)
        return next != null
    }

    fun renameFolder(folderId: String, name: String) {
        apply(items.map {
            if (it.id == folderId) it.copy(folderName = name) else it
        })
    }

    fun addPage() {
        pageCount++
        save()
    }

    /** 最後のページが空なら取り除く。 */
    fun removeLastPageIfEmpty(): Boolean {
        if (pageCount <= 1) return false
        val last = pageCount - 1
        if (items.any { it.page == last }) return false
        pageCount--
        save()
        return true
    }

    fun resetLayout() {
        placementRepository.clear()
        val layout = placementRepository.defaultLayout(apps)
        items.clear()
        items.addAll(layout.items)
        pageCount = layout.pageCount
        editMode = false
        openFolderId = null
        save()
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        settings = transform(settings)
        settingsRepository.save(settings)
    }
}
