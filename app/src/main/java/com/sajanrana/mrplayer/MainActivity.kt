package com.sajanrana.mrplayer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sajanrana.mrplayer.theme.ThemeManager
import com.sajanrana.mrplayer.ui.MainViewModel
import com.sajanrana.mrplayer.ui.MrPlayerRoot
import com.sajanrana.mrplayer.ui.theme.MrPlayerTheme
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var themeManager: ThemeManager
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val theme by themeManager.current.collectAsStateWithLifecycle(
                initialValue = com.sajanrana.mrplayer.theme.resolveTheme(viewModel.settings.value)
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val window = this.window

            val permissions = buildList {
                if (Build.VERSION.SDK_INT >= 33) {
                    add(Manifest.permission.READ_MEDIA_VIDEO)
                    add(Manifest.permission.READ_MEDIA_AUDIO)
                    add(Manifest.permission.READ_MEDIA_IMAGES)
                    add(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
            val launcher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                val granted = grants.any { it.value }
                if (granted || Build.VERSION.SDK_INT >= 33) {
                    viewModel.refreshLibrary()
                }
            }
            LaunchedEffect(Unit) {
                val missing = permissions.filter {
                    ContextCompat.checkSelfPermission(this@MainActivity, it) != PackageManager.PERMISSION_GRANTED
                }
                if (missing.isNotEmpty()) {
                    launcher.launch(missing.toTypedArray())
                } else {
                    viewModel.refreshLibrary()
                }
            }

            // Custom app title from Admin panel — applied reactively once settings load.
            // (Theme is NoActionBar, so also set the task description shown in recents.)
            LaunchedEffect(settings.customAppTitle) {
                val custom = settings.customAppTitle?.trim()
                if (!custom.isNullOrEmpty()) {
                    setTitle(custom)
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        setTaskDescription(
                            android.app.ActivityManager.TaskDescription(
                                custom, null, android.graphics.Color.BLACK
                            )
                        )
                    }
                }
            }
            // Keep the persisted launcher icon alias enabled (self-heal after reinstall).
            LaunchedEffect(settings.appIcon) {
                com.sajanrana.mrplayer.theme.AppIconManager.syncFromSetting(
                    applicationContext, settings.appIcon
                )
            }
            LaunchedEffect(theme) {
                // Edge-to-edge: background runs under the status/navigation bars.
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                // Frosty sky is mid-tone blue: white icons read best. Light themes
                // keep dark icons so they stay visible on pale surfaces.
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = theme.spec.light
                    isAppearanceLightNavigationBars = theme.spec.light
                }
                val bg = theme.background
                val drawable = android.graphics.drawable.ColorDrawable(
                    android.graphics.Color.argb(
                        255,
                        (bg.red * 255).toInt(),
                        (bg.green * 255).toInt(),
                        (bg.blue * 255).toInt()
                    )
                )
                window.decorView.background = drawable
            }
            val navController = rememberNavController()
            MrPlayerTheme(theme) {
                MrPlayerRoot(viewModel, navController)
            }
        }
    }
}
