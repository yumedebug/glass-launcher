package jp.amulab.glasslauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import jp.amulab.glasslauncher.ui.GlassLauncherRoot
import jp.amulab.glasslauncher.ui.LauncherViewModel
import jp.amulab.glasslauncher.ui.theme.GlassLauncherTheme
import jp.amulab.glasslauncher.util.IconCache

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // システム壁紙を透かして見せる (ガラスパネルの背景になる)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        setContent {
            GlassLauncherTheme {
                GlassLauncherRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // ホームキーが押されたら開いているものを閉じて先頭ページへ
        viewModel.onHomePressed()
    }

    override fun onResume() {
        super.onResume()
        // アプリのインストール/削除を反映する
        IconCache.clear()
        viewModel.reloadApps()
    }
}
