package jp.amulab.glasslauncher.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.ui.components.AppOrFolderItem
import jp.amulab.glasslauncher.ui.components.GlassPanel
import jp.amulab.glasslauncher.util.LauncherActions

/**
 * 下部固定のガラスドック (最大5個)。
 * 上スワイプでドロワー、編集モードでは削除・並び替え・追加・ホームへ戻す操作ができる。
 */
@Composable
fun DockBar(
    viewModel: LauncherViewModel,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = viewModel.settings
    val dock = viewModel.dockItems()

    GlassPanel(
        settings = settings,
        shape = RoundedCornerShape(40.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .pointerInput(viewModel.editMode) {
                if (viewModel.editMode) return@pointerInput
                var totalY = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalY = 0f },
                    onVerticalDrag = { change, amount ->
                        totalY += amount
                        change.consume()
                    },
                    onDragEnd = {
                        if (totalY < -80f) viewModel.drawerOpen = true
                    },
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (item in dock) {
                key(item.id) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .pointerInput(item.id, viewModel.editMode) {
                                detectTapGestures(
                                    onTap = {
                                        if (!viewModel.editMode) {
                                            when (item.type) {
                                                ItemType.APP -> item.app?.let {
                                                    LauncherActions.launchApp(context, it)
                                                }
                                                ItemType.FOLDER ->
                                                    viewModel.openFolderId = item.id
                                                else -> Unit
                                            }
                                        }
                                    },
                                    onLongPress = { viewModel.editMode = true },
                                )
                            }
                            .pointerInput(item.id, viewModel.editMode) {
                                if (!viewModel.editMode) return@pointerInput
                                var totalY = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { totalY = 0f },
                                    onVerticalDrag = { change, amount ->
                                        totalY += amount
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (totalY < -120f) {
                                            if (!viewModel.moveDockToHome(item.id, currentPage)) {
                                                Toast.makeText(
                                                    context,
                                                    "ホームに空きがありません",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    },
                                )
                            },
                    ) {
                        AppOrFolderItem(
                            item = item,
                            label = "",
                            settings = settings.copy(showLabels = false),
                            modifier = Modifier.size(72.dp),
                        )
                        if (viewModel.editMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE5534B))
                                    .clickable { viewModel.remove(item.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "×",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter),
                            ) {
                                DockMiniButton("◀") { viewModel.reorderDock(item.id, -1) }
                                DockMiniButton("▶") { viewModel.reorderDock(item.id, 1) }
                            }
                        }
                    }
                }
            }

            if (viewModel.editMode && dock.size < Grid.MAX_DOCK) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable { viewModel.addTarget = AddTarget.Dock },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "＋", color = Color.White, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun DockMiniButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = Color.White, fontSize = 9.sp)
    }
}
