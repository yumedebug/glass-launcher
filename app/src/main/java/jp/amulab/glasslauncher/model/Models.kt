package jp.amulab.glasslauncher.model

/** ホームに置けるアイテムの種類。 */
enum class ItemType { APP, FOLDER, CLOCK, DATE, BATTERY, WEATHER, MUSIC }

/** アプリへの参照。パッケージ名 + 起動アクティビティのクラス名。 */
data class AppRef(val pkg: String, val cls: String) {
    val key: String get() = "$pkg/$cls"
}

/** ドロワーに並ぶアプリ1件。 */
data class AppInfo(val label: String, val ref: AppRef)

/** ユーザーが設定画面で変えられる見た目のパラメータ。 */
data class LauncherSettings(
    /** ガラスパネルの不透明度 (0.15 - 0.9) */
    val glassOpacity: Float = 0.45f,
    /** ガラスパネルの角丸 dp (8 - 44) */
    val cornerRadius: Int = 28,
    /** 通知ドットや編集枠のアクセント色 (ARGB) */
    val accent: Long = 0xFFE8C39E,
    /** アイコンを白一色のシルエットにする */
    val monochromeIcons: Boolean = true,
    /** アイコンの下にラベルを出す */
    val showLabels: Boolean = false,
    /** 編集モードでグリッド線を出す */
    val showGrid: Boolean = true,
)

object Grid {
    const val COLS = 8
    const val ROWS = 14

    /** ドックのアイテムは page = DOCK_PAGE で表す。 */
    const val DOCK_PAGE = -1
    const val MAX_DOCK = 5

    /** 種類ごとの標準サイズ (列数, 行数)。 */
    fun defaultSpan(type: ItemType): Pair<Int, Int> = when (type) {
        ItemType.APP -> 2 to 2
        ItemType.FOLDER -> 2 to 2
        ItemType.CLOCK -> 4 to 4
        ItemType.DATE -> 4 to 2
        ItemType.BATTERY -> 4 to 2
        ItemType.WEATHER -> 4 to 2
        ItemType.MUSIC -> 4 to 4
    }

    /** 種類ごとの最小サイズ。リサイズはこれ未満にならない。 */
    fun minSpan(type: ItemType): Pair<Int, Int> = when (type) {
        ItemType.APP -> 2 to 2
        ItemType.FOLDER -> 2 to 2
        ItemType.CLOCK -> 3 to 3
        ItemType.DATE -> 2 to 2
        ItemType.BATTERY -> 2 to 2
        ItemType.WEATHER -> 2 to 2
        ItemType.MUSIC -> 3 to 3
    }

    /** リサイズできるか。アプリ単体は固定。 */
    fun resizable(type: ItemType): Boolean = type != ItemType.APP

    fun widgetLabel(type: ItemType): String = when (type) {
        ItemType.APP -> "アプリ"
        ItemType.FOLDER -> "フォルダ"
        ItemType.CLOCK -> "特大時計"
        ItemType.DATE -> "日付"
        ItemType.BATTERY -> "電池"
        ItemType.WEATHER -> "天気"
        ItemType.MUSIC -> "音楽"
    }
}
