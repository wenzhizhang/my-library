package top.dingfengbo.mylibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import top.dingfengbo.mylibrary.theme.MyLibraryTheme
import top.dingfengbo.mylibrary.ui.common.LiquidGlassBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as MyLibraryApp).container

        enableEdgeToEdge()
        setContent {
            val background by container.backgroundState.url.collectAsState()
            val dynamicColor by container.uiPreferences.dynamicColor.collectAsState(initial = false)
            MyLibraryTheme(dynamicColor = dynamicColor) {
                Box(Modifier.fillMaxSize()) {
                    LiquidGlassBackground(url = background)
                    AppNavigation(container, background)
                }
            }
        }
    }
}
