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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import jp.amulab.glasslauncher.ui.components.AppIcon
import jp.amulab.glasslauncher.ui.components.GlassCircle
import jp.amulab.glasslauncher.util.LauncherActions

/**
 * アプリドロワー。検索付き。
 * タップで起動、長押しでホームへ追加。
 */
@Composable
fun AppDrawer(viewModel: LauncherViewModel, currentPage: Int) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(viewModel.apps, query) {
        if (query.isBlank()) viewModel.apps
        else viewModel.apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { viewModel.drawerOpen = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                // 背景タップで閉じる処理を内側に伝播させない
                .clickable(enabled = false) {},
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("アプリを検索", color = Color.White.copy(alpha = 0.6f)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.12f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.12f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            )

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (viewModel.apps.isEmpty()) "アプリを読み込み中…" else "見つかりません",
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.ref.key }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.pointerInput(app.ref.key) {
                                detectTapGestures(
                                    onTap = {
                                        viewModel.drawerOpen = false
                                        LauncherActions.launchApp(context, app.ref)
                                    },
                                    onLongPress = {
                                        val added = viewModel.addApp(
                                            app.ref, AddTarget.Home(currentPage),
                                        )
                                        Toast.makeText(
                                            context,
                                            if (added) "ホームに追加しました"
                                            else "ホームに空きがありません",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        if (added) viewModel.drawerOpen = false
                                    },
                                )
                            },
                        ) {
                            GlassCircle(
                                settings = viewModel.settings,
                                modifier = Modifier.size(62.dp),
                            ) {
                                AppIcon(
                                    ref = app.ref,
                                    settings = viewModel.settings,
                                    modifier = Modifier
                                        .size(36.dp)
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
}
