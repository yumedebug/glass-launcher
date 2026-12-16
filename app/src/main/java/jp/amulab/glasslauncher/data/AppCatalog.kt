package jp.amulab.glasslauncher.data

import android.content.Context
import android.content.Intent
import jp.amulab.glasslauncher.model.AppInfo
import jp.amulab.glasslauncher.model.AppRef

/** 起動できるアプリの一覧取得。 */
object AppCatalog {

    fun loadApps(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) {
            emptyList()
        }
        return resolved
            .map { info ->
                AppInfo(
                    label = info.loadLabel(pm).toString(),
                    ref = AppRef(info.activityInfo.packageName, info.activityInfo.name),
                )
            }
            .filter { it.ref.pkg != context.packageName }
            .distinctBy { it.ref.key }
            .sortedBy { it.label.lowercase() }
    }

    /** パッケージ名の候補リストから、実在する最初のアプリを探す。初期レイアウト用。 */
    fun findByPackages(apps: List<AppInfo>, packages: List<String>): AppInfo? {
        for (pkg in packages) {
            apps.firstOrNull { it.ref.pkg == pkg }?.let { return it }
        }
        return null
    }
}
