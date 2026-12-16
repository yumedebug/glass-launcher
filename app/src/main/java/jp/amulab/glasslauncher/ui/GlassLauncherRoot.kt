package jp.amulab.glasslauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * 画面全体の組み立て。ホームの上にドロワー / フォルダ / 設定 / 追加シートを重ねる。
 * 戻るボタンは「開いているものを閉じる → 編集終了」の順で処理し、ホーム自体は終了しない。
 */
@Composable
fun GlassLauncherRoot(viewModel: LauncherViewModel) {
    BackHandler(enabled = true) {
        when {
            viewModel.addTarget != null -> viewModel.addTarget = null
            viewModel.openFolderId != null -> viewModel.openFolderId = null
            viewModel.settingsOpen -> viewModel.settingsOpen = false
            viewModel.drawerOpen -> viewModel.drawerOpen = false
            viewModel.editMode -> viewModel.editMode = false
            else -> Unit // ホームでは何もしない
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!viewModel.loaded) {
            Text(
                text = "読み込み中…",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            HomeScreen(viewModel = viewModel)
        }

        AnimatedVisibility(
            visible = viewModel.drawerOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            AppDrawer(viewModel = viewModel, currentPage = viewModel.currentPage)
        }

        val folder = viewModel.itemById(viewModel.openFolderId)
        AnimatedVisibility(
            visible = folder != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            if (folder != null) {
                FolderOverlay(viewModel = viewModel, folder = folder)
            }
        }

        AnimatedVisibility(
            visible = viewModel.settingsOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SettingsScreen(viewModel = viewModel)
        }

        viewModel.addTarget?.let { target ->
            AddSheet(viewModel = viewModel, target = target)
        }
    }
}
