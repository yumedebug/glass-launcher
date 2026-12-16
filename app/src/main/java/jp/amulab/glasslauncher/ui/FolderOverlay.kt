package jp.amulab.glasslauncher.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.ui.components.AppIcon
import jp.amulab.glasslauncher.ui.components.GlassCircle
import jp.amulab.glasslauncher.ui.components.GlassPanel
import jp.amulab.glasslauncher.util.LauncherActions

/**
 * 開いたフォルダ。タップで起動、長押しでホームへ取り出す。
 * 名前は上の入力欄で変更できる (空ならラベルなし)。
 */
@Composable
fun FolderOverlay(viewModel: LauncherViewModel, folder: LauncherItem) {
    val context = LocalContext.current
    var name by remember(folder.id) { mutableStateOf(folder.folderName) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { viewModel.openFolderId = null },
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            settings = viewModel.settings,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viewModel.renameFolder(folder.id, it)
                    },
                    placeholder = {
                        Text("フォルダ名 (空でもOK)", color = Color.White.copy(alpha = 0.55f))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.10f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (folder.folderApps.isEmpty()) {
                    Text(
                        text = "中身がありません",
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                    ) {
                        items(folder.folderApps, key = { it.key }) { ref ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.pointerInput(ref.key) {
                                    detectTapGestures(
                                        onTap = {
                                            viewModel.openFolderId = null
                                            LauncherActions.launchApp(context, ref)
                                        },
                                        onLongPress = {
                                            val ok = viewModel.takeOutOfFolder(folder.id, ref)
                                            Toast.makeText(
                                                context,
                                                if (ok) "ホームへ取り出しました"
                                                else "ホームに空きがありません",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                            if (ok) viewModel.openFolderId = null
                                        },
                                    )
                                },
                            ) {
                                GlassCircle(
                                    settings = viewModel.settings,
                                    modifier = Modifier.size(60.dp),
                                ) {
                                    AppIcon(
                                        ref = ref,
                                        settings = viewModel.settings,
                                        modifier = Modifier
                                            .size(35.dp)
                                            .align(Alignment.Center),
                                    )
                                }
                                Text(
                                    text = viewModel.appLabel(ref),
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

                Text(
                    text = "長押しでホームへ取り出せます",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}
