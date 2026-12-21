package com.ankursingh.postdocfunding

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ankursingh.postdocfunding.data.ThemeMode
import com.ankursingh.postdocfunding.ui.AppRoot
import com.ankursingh.postdocfunding.ui.MainViewModel
import com.ankursingh.postdocfunding.ui.theme.GlobalPostdocFundingTheme
import com.ankursingh.postdocfunding.util.AppStrings

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val state by vm.uiState.collectAsState()
            val useDark = when (state.displaySettings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val hideRecents = state.securitySettings.hideInRecentsFlagSecure
            SideEffect {
                val style = if (useDark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                if (hideRecents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            GlobalPostdocFundingTheme(
                themeMode = state.displaySettings.themeMode,
                fontScale = state.displaySettings.fontScale,
                isRtl = AppStrings.isRtlActive(state.displaySettings, state.customLanguages),
            ) {
                AppRoot(vm)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        vm.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        vm.onAppResumed()
    }
}
