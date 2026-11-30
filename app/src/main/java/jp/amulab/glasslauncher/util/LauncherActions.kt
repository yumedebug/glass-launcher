package jp.amulab.glasslauncher.util

import android.content.Context
import android.content.Intent
import android.widget.Toast

fun launchApp(context: Context, packageName: String): Boolean {
    val manager = context.packageManager
    val intent = manager.getLaunchIntentForPackage(packageName)
        ?: Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(packageName)
        }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrElse {
        Toast.makeText(context, "アプリを起動できません", Toast.LENGTH_SHORT).show()
        false
    }
}
