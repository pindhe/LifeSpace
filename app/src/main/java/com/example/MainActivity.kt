package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.ui.navigation.LifeSpaceAppShell
import com.example.ui.theme.LifeSpaceTheme
import com.example.viewmodel.LifeSpaceViewModel
import com.example.widget.LifeSpaceWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val widgetActionFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetActionFlow.value = intent?.getStringExtra(LifeSpaceWidgetProvider.EXTRA_WIDGET_ACTION)
        enableEdgeToEdge()
        setContent {
            val viewModel: LifeSpaceViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val pendingAction by widgetActionFlow.collectAsStateWithLifecycle()
            val strings = stringsFor(settings.language)

            CompositionLocalProvider(LocalStrings provides strings) {
                LifeSpaceTheme(themeMode = settings.themeMode) {
                    LifeSpaceAppShell(
                        viewModel = viewModel,
                        pendingWidgetAction = pendingAction,
                        onWidgetActionConsumed = { widgetActionFlow.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetActionFlow.value = intent.getStringExtra(LifeSpaceWidgetProvider.EXTRA_WIDGET_ACTION)
    }
}
