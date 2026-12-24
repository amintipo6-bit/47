package com.example.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.SetFileEntry
import com.example.ui.components.ConsoleHeader
import com.example.ui.components.InspectorCard
import com.example.ui.components.PasswordCard
import com.example.ui.theme.ConsoleTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun KorgSetReaderScreen(
    state: KorgReaderUiState,
    onToggleTheme: () -> Unit,
    onPickFileResult: (Uri) -> Unit,
    onPickFolderResult: (Uri) -> Unit,
    onSelectFolderFile: (SetFileEntry) -> Unit,
    onScanExtract: () -> Unit,
    onSelectInspectorTab: (InspectorTab) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onClearSelection: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var copiedRecently by remember { mutableStateOf(false) }

    val passwordCopiedMsg = stringResource(R.string.password_copied)
    val previewCopiedMsg = stringResource(R.string.preview_copied)

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickFileResult(uri)
        }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onPickFolderResult(treeUri)
        }
    }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(2000L)
            copiedRecently = false
        }
    }

    val isLoading = state.status is ReaderStatus.Loading || state.isScanningFolder
    val loadedDocument = (state.status as? ReaderStatus.Loaded)?.document
    val hasSelection = state.activeUri != null || state.folderFiles.isNotEmpty()
    val consoleColors = ConsoleTheme.colors

    val copyPasswordAction: (String) -> Unit = { password ->
        if (password.isNotEmpty()) {
            copyToClipboard(context, label = "Korg SET Password", text = password, sensitive = true)
            copiedRecently = true
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(passwordCopiedMsg)
            }
        }
    }

    val copyPreviewAction: (String) -> Unit = { previewText ->
        if (previewText.isNotEmpty()) {
            copyToClipboard(context, label = "Korg SET Preview", text = previewText, sensitive = false)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(previewCopiedMsg)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(consoleColors.canvasGlowStart, consoleColors.canvasGlowEnd)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isExpanded = maxWidth >= 720.dp
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val contentModifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isExpanded) 1080.dp else 600.dp)

                    ConsoleHeader(
                        isPlatformCharset = state.isPlatformCharset,
                        darkTheme = state.darkTheme,
                        onToggleTheme = onToggleTheme,
                        modifier = contentModifier
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    AnimatedVisibility(
                        visible = isLoading,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = contentModifier
                    ) {
                        Column {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("loading_progress_bar"),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }

                    if (isExpanded) {
                        Row(
                            modifier = contentModifier,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(0.95f)) {
                                ActionButtonsBlock(
                                    enabled = !isLoading,
                                    canScan = hasSelection,
                                    folderFileCount = state.folderFiles.size,
                                    onPickFile = { pickFileLauncher.launch(arrayOf("*/*")) },
                                    onPickFolder = { pickFolderLauncher.launch(null) },
                                    onScanExtract = onScanExtract
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                PasswordCard(
                                    status = state.status,
                                    passwordVisible = state.passwordVisible,
                                    copiedRecently = copiedRecently,
                                    onToggleVisibility = onTogglePasswordVisibility,
                                    onCopyPassword = copyPasswordAction
                                )
                            }
                            InspectorCard(
                                document = loadedDocument,
                                folderName = state.folderName,
                                folderFiles = state.folderFiles,
                                folderScanResults = state.folderScanResults,
                                activeUri = state.activeUri,
                                inspectorTab = state.inspectorTab,
                                onSelectTab = onSelectInspectorTab,
                                onSelectFolderFile = onSelectFolderFile,
                                onClearSelection = onClearSelection,
                                onCopyPreview = copyPreviewAction,
                                onCopyPassword = copyPasswordAction,
                                modifier = Modifier.weight(1.15f)
                            )
                        }
                    } else {
                        Column(modifier = contentModifier) {
                            ActionButtonsBlock(
                                enabled = !isLoading,
                                canScan = hasSelection,
                                folderFileCount = state.folderFiles.size,
                                onPickFile = { pickFileLauncher.launch(arrayOf("*/*")) },
                                onPickFolder = { pickFolderLauncher.launch(null) },
                                onScanExtract = onScanExtract
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            PasswordCard(
                                status = state.status,
                                passwordVisible = state.passwordVisible,
                                copiedRecently = copiedRecently,
                                onToggleVisibility = onTogglePasswordVisibility,
                                onCopyPassword = copyPasswordAction
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            InspectorCard(
                                document = loadedDocument,
                                folderName = state.folderName,
                                folderFiles = state.folderFiles,
                                folderScanResults = state.folderScanResults,
                                activeUri = state.activeUri,
                                inspectorTab = state.inspectorTab,
                                onSelectTab = onSelectInspectorTab,
                                onSelectFolderFile = onSelectFolderFile,
                                onClearSelection = onClearSelection,
                                onCopyPreview = copyPreviewAction,
                                onCopyPassword = copyPasswordAction
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionButtonsBlock(
    enabled: Boolean,
    canScan: Boolean,
    folderFileCount: Int,
    onPickFile: () -> Unit,
    onPickFolder: () -> Unit,
    onScanExtract: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPickFile,
                enabled = enabled,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("pick_file_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = stringResource(R.string.cd_pick_file),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_pick_file),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onPickFolder,
                enabled = enabled,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, ConsoleTheme.colors.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("pick_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.cd_pick_folder),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_pick_folder),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FilledTonalButton(
            onClick = onScanExtract,
            enabled = enabled && canScan,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("scan_extract_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (folderFileCount > 1) {
                    stringResource(R.string.btn_scan_all_folder, folderFileCount)
                } else {
                    stringResource(R.string.btn_scan_extract)
                },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    sensitive: Boolean
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
        clip.description.extras = extras
    }
    clipboard.setPrimaryClip(clip)
}
