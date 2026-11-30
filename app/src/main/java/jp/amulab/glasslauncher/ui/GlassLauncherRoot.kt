package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import jp.amulab.glasslauncher.ui.components.LocalGlassAccent
import jp.amulab.glasslauncher.ui.theme.Ink
import jp.amulab.glasslauncher.util.launchApp

@Composable
fun GlassLauncherRoot() {
    val viewModel: LauncherViewModel = viewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAll()
    }

    val accent = Color(settings.accentColor)
    val baseScheme = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = baseScheme.copy(
            primary = accent,
            onPrimary = Ink,
            secondary = accent,
            onSecondary = Ink
        )
    ) {
        CompositionLocalProvider(LocalGlassAccent provides accent) {
            Box(Modifier.fillMaxSize()) {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenDrawer = { drawerOpen = true },
                    onOpenSettings = { settingsOpen = true }
                )

                if (drawerOpen) {
                    AppDrawer(
                        apps = apps,
                        settings = settings,
                        onDismiss = { drawerOpen = false },
                        onLaunch = { packageName ->
                            drawerOpen = false
                            launchApp(context, packageName)
                        },
                        onOpenSettings = {
                            drawerOpen = false
                            settingsOpen = true
                        }
                    )
                }

                if (settingsOpen) {
                    SettingsScreen(
                        settings = settings,
                        onUpdate = viewModel::updateSettings,
                        onBack = { settingsOpen = false }
                    )
                }
            }
        }
    }
}
