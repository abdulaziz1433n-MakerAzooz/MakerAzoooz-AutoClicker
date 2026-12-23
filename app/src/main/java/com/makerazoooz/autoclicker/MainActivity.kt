package com.makerazoooz.autoclicker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makerazoooz.autoclicker.ui.screens.MainViewModel
import com.makerazoooz.autoclicker.ui.screens.MakerAzooozRoot
import com.makerazoooz.autoclicker.ui.theme.MakerAzooozTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            MakerAzooozTheme(themeMode = settings.themeMode) {
                MakerAzooozRoot(viewModel = viewModel)
            }
        }
    }
}
