package jp.amulab.glasslauncher.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.ui.components.AppIcon
import jp.amulab.glasslauncher.ui.components.GlassCircle

/**
 * 編集モードの「＋追加」シート。
 * ホーム向けは内蔵ウィジェット5種 + アプリ、ドック向けはアプリのみ。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(viewModel: LauncherViewModel, target: AddTarget) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { viewModel.addTarget = null },
        sheetState = sheetState,
        containerColor = Color(0xFF1C1915),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = when (target) {
                    is AddTarget.Home -> "ホームに追加"
                    AddTarget.Dock -> "ドックに追加"
                },
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )

            if (target is AddTarget.Home) {
                Text(
                    text = "ウィジェット",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
                val widgets = listOf(
                    ItemType.CLOCK, ItemType.DATE, ItemType.BATTERY,
                    ItemType.WEATHER, ItemType.MUSIC,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (type in widgets) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    val added = viewModel.addWidget(type, target.page)
                                    Toast.makeText(
                                        context,
                                        if (added) "${Grid.widgetLabel(type)}を追加しました"
                                        else "空きスペースがありません",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    if (added) viewModel.addTarget = null
                                }
                                .padding(6.dp),
                        ) {
                            GlassCircle(
                                settings = viewModel.settings,
                                modifier = Modifier.size(56.dp),
                            ) {
                                Text(
                                    text = when (type) {
                                        ItemType.CLOCK -> "🕐"
                                        ItemType.DATE -> "📅"
                                        ItemType.BATTERY -> "🔋"
                                        ItemType.WEATHER -> "☁"
                                        ItemType.MUSIC -> "♪"
                                        else -> ""
                                    },
                                    fontSize = 22.sp,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                            Text(
                                text = Grid.widgetLabel(type),
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = "アプリ",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
            ) {
                items(viewModel.apps, key = { it.ref.key }) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            val added = viewModel.addApp(app.ref, target)
                            Toast.makeText(
                                context,
                                if (added) "追加しました" else "空きスペースがありません",
                                Toast.LENGTH_SHORT,
                            ).show()
                            if (added) viewModel.addTarget = null
                        },
                    ) {
                        GlassCircle(
                            settings = viewModel.settings,
                            modifier = Modifier.size(58.dp),
                        ) {
                            AppIcon(
                                ref = app.ref,
                                settings = viewModel.settings,
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.Center),
                            )
                        }
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
