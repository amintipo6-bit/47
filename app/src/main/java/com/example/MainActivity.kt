package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.KorgSetReaderScreen
import com.example.ui.KorgSetViewModel
import com.example.ui.theme.KorgSetReaderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: KorgSetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.darkTheme) {
                if (uiState.darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            KorgSetReaderTheme(darkTheme = uiState.darkTheme) {
                KorgSetReaderScreen(
                    state = uiState,
                    onToggleTheme = viewModel::toggleTheme,
                    onPickFileResult = { uri ->
                        viewModel.loadSingleFile(contentResolver, uri)
                    },
                    onPickFolderResult = { treeUri ->
                        viewModel.loadSetFolder(contentResolver, treeUri)
                    },
                    onSelectFolderFile = { entry ->
                        viewModel.selectFolderFile(contentResolver, entry)
                    },
                    onScanExtract = {
                        viewModel.scanCurrentSelection(contentResolver)
                    },
                    onSelectInspectorTab = viewModel::selectInspectorTab,
                    onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                    onClearSelection = viewModel::clearSelection
                )
            }
        }
    }
}
