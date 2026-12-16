package jp.amulab.glasslauncher.data

import android.content.Context
import jp.amulab.glasslauncher.model.AppInfo
import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import java.io.File

/** レイアウトの読み書きと、初回起動時の初期レイアウト生成。 */
class PlacementRepository(private val context: Context) {

    private val file: File get() = File(context.filesDir, "layout.json")

    fun load(): LayoutData? {
        return try {
            if (!file.exists()) null else LayoutJson.decode(file.readText())
        } catch (e: Exception) {
            null
        }
    }

    fun save(layout: LayoutData) {
        try {
            val tmp = File(context.filesDir, "layout.json.tmp")
            tmp.writeText(LayoutJson.encode(layout))
            tmp.renameTo(file)
        } catch (e: Exception) {
            // 保存失敗でホームを落とさない。次回の変更で再試行される
        }
    }

    fun clear() {
        try {
            file.delete()
        } catch (e: Exception) {
            // ignore
        }
    }

    /**
     * 参考画像の配置を再現した初期レイアウト。
     * アプリは実在するものだけを候補から拾い、無ければその枠は空ける。
     */
    fun defaultLayout(apps: List<AppInfo>): LayoutData {
        val items = mutableListOf<LauncherItem>()

        fun widget(type: ItemType, col: Int, row: Int) {
            val (sx, sy) = Grid.defaultSpan(type)
            items.add(LauncherItem(type = type, page = 0, col = col, row = row, spanX = sx, spanY = sy))
        }

        fun appAt(packages: List<String>, col: Int, row: Int, page: Int = 0) {
            val found = AppCatalog.findByPackages(apps, packages) ?: return
            items.add(
                LauncherItem(
                    type = ItemType.APP, page = page, col = col, row = row,
                    spanX = 2, spanY = 2, app = found.ref,
                )
            )
        }

        fun folderAt(name: String, packages: List<List<String>>, col: Int, row: Int, span: Int = 2) {
            val refs = packages.mapNotNull { AppCatalog.findByPackages(apps, it)?.ref }
            if (refs.isEmpty()) return
            items.add(
                LauncherItem(
                    type = ItemType.FOLDER, page = 0, col = col, row = row,
                    spanX = span, spanY = span, folderName = name, folderApps = refs,
                )
            )
        }

        // 上段: 特大時計 + 電池、日付 + 音楽
        widget(ItemType.CLOCK, 0, 0)
        widget(ItemType.BATTERY, 4, 0)
        widget(ItemType.DATE, 0, 4)
        widget(ItemType.MUSIC, 4, 2)
        // 中段: 天気 + 設定系フォルダ
        widget(ItemType.WEATHER, 0, 6)
        folderAt(
            "", listOf(
                listOf("com.android.settings"),
                listOf("com.google.android.apps.photos", "com.android.gallery3d"),
                listOf("com.google.android.apps.nbu.files", "com.android.documentsui"),
            ), col = 4, row = 6, span = 4,
        )
        // アイコン列
        appAt(listOf("com.google.android.GoogleCamera", "com.android.camera2", "com.android.camera"), 0, 8)
        appAt(listOf("com.google.android.apps.nbu.files", "com.android.documentsui"), 2, 8)
        folderAt(
            "", listOf(
                listOf("com.google.android.apps.walletnfcrel", "com.google.android.apps.pay"),
                listOf("jp.co.yahoo.android.yjtop", "com.yahoo.mobile.client.android.mail"),
                listOf("com.amazon.mShop.android.shopping", "jp.amazon.mShop.android"),
                listOf("com.google.android.apps.maps"),
            ), col = 4, row = 10,
        )
        folderAt(
            "", listOf(
                listOf("com.google.android.gm"),
                listOf("com.google.android.calendar"),
                listOf("com.google.android.apps.messaging"),
                listOf("com.android.chrome", "org.mozilla.firefox"),
            ), col = 6, row = 10,
        )
        // AI系の小ドック代わりのフォルダ
        folderAt(
            "", listOf(
                listOf("com.google.android.apps.bard", "com.google.android.apps.gemini"),
                listOf("com.openai.chatgpt"),
                listOf("com.anthropic.claude"),
            ), col = 0, row = 10, span = 4,
        )

        // ドック: X / Discord+LINEフォルダ / Firefox / Playストア
        var dockCol = 0
        fun dockApp(packages: List<String>) {
            val found = AppCatalog.findByPackages(apps, packages) ?: return
            if (dockCol >= Grid.MAX_DOCK) return
            items.add(
                LauncherItem(
                    type = ItemType.APP, page = Grid.DOCK_PAGE, col = dockCol, row = 0,
                    spanX = 2, spanY = 2, app = found.ref,
                )
            )
            dockCol++
        }
        dockApp(listOf("com.twitter.android"))
        val chatRefs = listOf(
            listOf("com.discord"),
            listOf("jp.naver.line.android"),
        ).mapNotNull { AppCatalog.findByPackages(apps, it)?.ref }
        if (chatRefs.isNotEmpty() && dockCol < Grid.MAX_DOCK) {
            items.add(
                LauncherItem(
                    type = ItemType.FOLDER, page = Grid.DOCK_PAGE, col = dockCol, row = 0,
                    spanX = 2, spanY = 2, folderApps = chatRefs,
                )
            )
            dockCol++
        }
        dockApp(listOf("org.mozilla.firefox", "com.android.chrome"))
        dockApp(listOf("com.android.vending"))

        return LayoutData(items = items, pageCount = 1)
    }
}
