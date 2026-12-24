package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.LegacyPasswordExtractor
import com.example.core.SetFileEntry
import com.example.ui.FolderScanEntryResult
import com.example.ui.InspectorTab
import com.example.ui.LoadedDocument
import com.example.ui.theme.ConsoleTheme
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun InspectorCard(
    document: LoadedDocument?,
    folderName: String?,
    folderFiles: List<SetFileEntry>,
    folderScanResults: List<FolderScanEntryResult>,
    activeUri: Uri?,
    inspectorTab: InspectorTab,
    onSelectTab: (InspectorTab) -> Unit,
    onSelectFolderFile: (SetFileEntry) -> Unit,
    onClearSelection: () -> Unit,
    onCopyPreview: (String) -> Unit,
    onCopyPassword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val consoleColors = ConsoleTheme.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, consoleColors.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (folderName != null) Icons.Rounded.FolderOpen
                            else Icons.Rounded.Description,
                            contentDescription = stringResource(
                                if (folderName != null) R.string.cd_folder_icon
                                else R.string.cd_file_icon
                            ),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_selected_file),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = document?.displayLabel ?: stringResource(R.string.file_none),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (document != null) JetBrainsMonoFamily
                                    else MaterialTheme.typography.titleSmall.fontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("selected_file_name_text")
                            )
                        }
                        if (document != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatByteSize(document.byteLength),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (document.isStreamedLargeFile) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Speed,
                                                contentDescription = null,
                                                tint = consoleColors.accentCyan,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.label_large_file_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = consoleColors.accentCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (document != null) {
                    IconButton(
                        onClick = onClearSelection,
                        modifier = Modifier.testTag("clear_selection_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_selection),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (document == null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.file_none_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (folderFiles.size > 1) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.label_folder_files),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("folder_files_row")
                ) {
                    items(folderFiles, key = { it.uri.toString() }) { entry ->
                        val selected = entry.uri == activeUri
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFolderFile(entry) },
                            label = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = entry.name,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            },
                            leadingIcon = if (entry.isPriorityCandidate) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            if (folderScanResults.isNotEmpty()) {
                val foundCount = folderScanResults.count {
                    it.status == LegacyPasswordExtractor.ExtractionStatus.FOUND
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = consoleColors.subtleDivider)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.label_scan_results),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (foundCount > 0) {
                        stringResource(R.string.scan_summary_found, foundCount, folderScanResults.size)
                    } else {
                        stringResource(R.string.scan_summary_none, folderScanResults.size)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (foundCount > 0) consoleColors.statusFound
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("folder_scan_results_list")
                ) {
                    folderScanResults.forEach { result ->
                        val hasPw = result.status == LegacyPasswordExtractor.ExtractionStatus.FOUND
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = consoleColors.displayRecessed,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (hasPw) consoleColors.statusFound.copy(alpha = 0.45f)
                                else consoleColors.subtleDivider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectFolderFile(result.entry) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (hasPw) Icons.Rounded.Key else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (hasPw) consoleColors.statusFound
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = result.entry.name,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (hasPw) result.password else "—",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                color = if (hasPw) consoleColors.statusFound
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (hasPw) {
                                    IconButton(
                                        onClick = { onCopyPassword(result.password) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_password),
                                            tint = consoleColors.statusFound,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = consoleColors.subtleDivider)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_preview),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (document != null) {
                        val shownBytes = if (inspectorTab == InspectorTab.CP858_TEXT) {
                            document.previewBytesShown
                        } else {
                            minOf(document.byteLength.toInt(), 512)
                        }
                        Text(
                            text = stringResource(R.string.preview_limit_note, shownBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (document != null) {
                    val activePreviewText = if (inspectorTab == InspectorTab.CP858_TEXT) {
                        document.cp858Preview
                    } else {
                        document.hexPreview
                    }
                    IconButton(
                        onClick = { onCopyPreview(activePreviewText) },
                        modifier = Modifier.testTag("copy_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_preview_copy),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = inspectorTab == InspectorTab.CP858_TEXT,
                    onClick = { onSelectTab(InspectorTab.CP858_TEXT) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_cp858_text")
                ) {
                    Text(
                        text = stringResource(R.string.tab_cp858_text),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                SegmentedButton(
                    selected = inspectorTab == InspectorTab.HEX_DUMP,
                    onClick = { onSelectTab(InspectorTab.HEX_DUMP) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_hex_dump")
                ) {
                    Text(
                        text = stringResource(R.string.tab_hex_dump),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = consoleColors.displayRecessed,
                border = BorderStroke(1.dp, consoleColors.subtleDivider)
            ) {
                AnimatedContent(
                    targetState = Pair(inspectorTab, document),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "preview_mode_anim"
                ) { (tab, doc) ->
                    if (doc == null) {
                        Text(
                            text = stringResource(
                                if (tab == InspectorTab.CP858_TEXT) R.string.preview_empty
                                else R.string.preview_hex_empty
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    } else {
                        val content = if (tab == InspectorTab.CP858_TEXT) {
                            doc.cp858Preview
                        } else {
                            doc.hexPreview
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val hScroll = rememberScrollState()
                            SelectionContainer {
                                Text(
                                    text = content,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 17.sp,
                                    color = if (tab == InspectorTab.HEX_DUMP) consoleColors.accentCyan
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(hScroll)
                                        .padding(14.dp)
                                        .testTag("preview_output_text")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatByteSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%,d bytes (%.2f MB)", bytes, bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%,d bytes (%.1f KB)", bytes, bytes / 1024.0)
        bytes >= 0L -> String.format(Locale.US, "%,d bytes", bytes)
        else -> "Unknown size"
    }
}
