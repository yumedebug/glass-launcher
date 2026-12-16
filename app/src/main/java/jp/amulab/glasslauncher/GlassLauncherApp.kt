package jp.amulab.glasslauncher

import android.app.Application
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class GlassLauncherApp : Application()

/** パッケージごとの通知数。通知ドットの表示に使う。 */
object NotificationCounts {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts

    fun update(map: Map<String, Int>) {
        _counts.value = map
    }
}

/**
 * 通知アクセスが許可されたときだけシステムが接続するサービス。
 * 役割は2つ: 通知ドット用の件数集計と、MediaSession 取得の許可証。
 * 通知の中身は読まない・保存しない。
 */
class NotifyService : NotificationListenerService() {

    override fun onListenerConnected() {
        refresh()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onListenerDisconnected() {
        NotificationCounts.update(emptyMap())
    }

    private fun refresh() {
        try {
            val counts = activeNotifications
                .filter { it.isClearable }
                .groupingBy { it.packageName }
                .eachCount()
            NotificationCounts.update(counts)
        } catch (e: Exception) {
            // 接続直後などは取れないことがある
        }
    }
}
