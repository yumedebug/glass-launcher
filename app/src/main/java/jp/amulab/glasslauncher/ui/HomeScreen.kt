package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.ui.components.GlassPanel

/**
 * ホーム画面全体: ページ送りグリッド + ページインジケータ + ドック。
 * 編集モードでは上部にツールバーを出す。
 */
@Composable
fun HomeScreen(viewModel: LauncherViewModel) {
    val pagerState = rememberPagerState(pageCount = { viewModel.pageCount })

    LaunchedEffect(pagerState.currentPage) {
        viewModel.currentPage = pagerState.currentPage
    }
    LaunchedEffect(viewModel.homePressCount) {
        if (viewModel.homePressCount > 0 && pagerState.currentPage != 0) {
            pagerState.animateScrollToPage(0)
        }
    }
    // ページ数が減ったときに範囲外へ行かないようにする
    LaunchedEffect(viewModel.pageCount) {
        if (pagerState.currentPage >= viewModel.pageCount) {
            pagerState.scrollToPage((viewModel.pageCount - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp),
    ) {
        if (viewModel.editMode) {
            EditToolbar(
                viewModel = viewModel,
                currentPage = pagerState.currentPage,
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }

        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !viewModel.editMode,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            PageGrid(viewModel = viewModel, page = page)
        }

        // ページインジケータ (タップでドロワー)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clickable { viewModel.drawerOpen = true },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (viewModel.pageCount > 1) {
                for (i in 0 until viewModel.pageCount) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (i == pagerState.currentPage) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == pagerState.currentPage) Color.White
                                else Color.White.copy(alpha = 0.45f)
                            )
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.55f))
                )
            }
        }

        DockBar(
            viewModel = viewModel,
            currentPage = pagerState.currentPage,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun EditToolbar(viewModel: LauncherViewModel, currentPage: Int) {
    GlassPanel(
        settings = viewModel.settings,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolbarButton("＋ 追加") {
                viewModel.addTarget = AddTarget.Home(currentPage)
            }
            ToolbarButton("ページ追加") { viewModel.addPage() }
            ToolbarButton("⚙ 設定") { viewModel.settingsOpen = true }
            ToolbarButton("完了", bold = true) {
                viewModel.removeLastPageIfEmpty()
                viewModel.editMode = false
            }
        }
    }
}

@Composable
private fun ToolbarButton(label: String, bold: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
