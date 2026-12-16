package jp.amulab.glasslauncher.data

import jp.amulab.glasslauncher.model.AppRef
import jp.amulab.glasslauncher.model.ItemType
import org.json.JSONArray
import org.json.JSONObject

/**
 * レイアウトのJSON直列化。
 * v0.2 では Room をやめて素のJSONファイル保存にした。
 * フォルダの中身のような入れ子構造をそのまま持てるし、
 * 壊れたときはファイル1個を消せば初期化できるため。
 */
object LayoutJson {

    fun encode(layout: LayoutData): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("pageCount", layout.pageCount)
        val arr = JSONArray()
        for (item in layout.items) {
            val o = JSONObject()
            o.put("id", item.id)
            o.put("type", item.type.name)
            o.put("page", item.page)
            o.put("col", item.col)
            o.put("row", item.row)
            o.put("spanX", item.spanX)
            o.put("spanY", item.spanY)
            item.app?.let {
                o.put("pkg", it.pkg)
                o.put("cls", it.cls)
            }
            if (item.type == ItemType.FOLDER) {
                o.put("folderName", item.folderName)
                val apps = JSONArray()
                for (ref in item.folderApps) {
                    val a = JSONObject()
                    a.put("pkg", ref.pkg)
                    a.put("cls", ref.cls)
                    apps.put(a)
                }
                o.put("folderApps", apps)
            }
            arr.put(o)
        }
        root.put("items", arr)
        return root.toString()
    }

    /** 壊れていたら null を返す。呼び出し側は初期レイアウトにフォールバックする。 */
    fun decode(text: String): LayoutData? {
        return try {
            val root = JSONObject(text)
            val pageCount = root.optInt("pageCount", 1).coerceAtLeast(1)
            val arr = root.optJSONArray("items") ?: JSONArray()
            val items = mutableListOf<LauncherItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = runCatching { ItemType.valueOf(o.getString("type")) }.getOrNull()
                    ?: continue
                val app = if (o.has("pkg") && o.has("cls")) {
                    AppRef(o.getString("pkg"), o.getString("cls"))
                } else null
                val folderApps = mutableListOf<AppRef>()
                val fa = o.optJSONArray("folderApps")
                if (fa != null) {
                    for (j in 0 until fa.length()) {
                        val a = fa.optJSONObject(j) ?: continue
                        folderApps.add(AppRef(a.getString("pkg"), a.getString("cls")))
                    }
                }
                items.add(
                    LauncherItem(
                        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        type = type,
                        page = o.optInt("page", 0),
                        col = o.optInt("col", 0),
                        row = o.optInt("row", 0),
                        spanX = o.optInt("spanX", 2).coerceAtLeast(1),
                        spanY = o.optInt("spanY", 2).coerceAtLeast(1),
                        app = app,
                        folderName = o.optString("folderName", ""),
                        folderApps = folderApps,
                    )
                )
            }
            LayoutData(items, pageCount)
        } catch (e: Exception) {
            null
        }
    }
}
