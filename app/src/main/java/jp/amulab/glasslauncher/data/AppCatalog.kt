package jp.amulab.glasslauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import jp.amulab.glasslauncher.model.AppEntry
import java.text.Collator
import java.util.Locale

class AppCatalog(context: Context) {
    private val appContext = context.applicationContext

    fun loadApps(): List<AppEntry> {
        val manager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            manager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        }.getOrDefault(emptyList())

        val ownPackage = appContext.packageName
        return resolved.asSequence()
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val packageName = activity.packageName ?: return@mapNotNull null
                if (packageName == ownPackage) return@mapNotNull null
                if (!activity.enabled) return@mapNotNull null
                val label = runCatching { info.loadLabel(manager).toString() }
                    .getOrDefault(packageName)
                AppEntry(packageName = packageName, label = label.ifBlank { packageName })
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy(Collator.getInstance(Locale.JAPAN)) { it.label })
            .toList()
    }
}
