package jp.amulab.glasslauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.NotificationCounts
import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.model.AppRef
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.util.IconCache

/** アプリのアイコン画像。モノクロ設定なら白シルエットで描く。 */
@Composable
fun AppIcon(
    ref: AppRef,
    settings: LauncherSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap = remember(ref.key) { IconCache.icon(context, ref) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            colorFilter = if (settings.monochromeIcons) {
                ColorFilter.tint(Color.White)
            } else null,
        )
    } else {
        // アイコンが取れないアプリは頭文字で代用
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = ref.pkg.substringAfterLast('.').take(1).uppercase(),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** 通知ドット。 */
@Composable
fun NotificationDot(settings: LauncherSettings, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(Color(settings.accent))
    )
}

/**
 * アプリ / フォルダ アイテムの見た目。
 * ジェスチャは呼び出し側 (PageGrid / DockBar) が付ける。
 */
@Composable
fun AppOrFolderItem(
    item: LauncherItem,
    label: String,
    settings: LauncherSettings,
    modifier: Modifier = Modifier,
) {
    val counts by NotificationCounts.counts.collectAsState()
    val hasNotification = when (item.type) {
        ItemType.APP -> (counts[item.app?.pkg] ?: 0) > 0
        ItemType.FOLDER -> item.folderApps.any { (counts[it.pkg] ?: 0) > 0 }
        else -> false
    }
    val isLargeFolder = item.type == ItemType.FOLDER && item.spanX >= 4

    Column(
        modifier = modifier.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .fillMaxSize(if (isLargeFolder) 1f else 0.92f),
            contentAlignment = Alignment.Center,
        ) {
            if (isLargeFolder) {
                GlassPanel(settings = settings, modifier = Modifier.fillMaxSize()) {
                    FolderMiniGrid(item = item, settings = settings, large = true)
                }
            } else {
                GlassCircle(settings = settings, modifier = Modifier.fillMaxSize()) {
                    when (item.type) {
                        ItemType.APP -> item.app?.let { ref ->
                            AppIcon(
                                ref = ref,
                                settings = settings,
                                modifier = Modifier
                                    .fillMaxSize(0.58f)
                                    .align(Alignment.Center),
                            )
                        }
                        ItemType.FOLDER -> FolderMiniGrid(
                            item = item, settings = settings, large = false,
                        )
                        else -> Unit
                    }
                }
            }
            if (hasNotification) {
                NotificationDot(
                    settings = settings,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        if (settings.showLabels && label.isNotBlank()) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** フォルダの中身を2×2のミニアイコンで見せる。 */
@Composable
private fun FolderMiniGrid(
    item: LauncherItem,
    settings: LauncherSettings,
    large: Boolean,
) {
    val shown = item.folderApps.take(4)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (large) 18.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (large) 14.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (rowIndex in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(if (large) 14.dp else 6.dp)) {
                    for (colIndex in 0..1) {
                        val ref = shown.getOrNull(rowIndex * 2 + colIndex)
                        Box(
                            modifier = Modifier.size(if (large) 44.dp else 22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ref != null) {
                                AppIcon(ref = ref, settings = settings, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }
}
