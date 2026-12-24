package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.ui.ErrorKind
import com.example.ui.ReaderStatus
import com.example.ui.theme.ConsoleTheme
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun PasswordCard(
    status: ReaderStatus,
    passwordVisible: Boolean,
    copiedRecently: Boolean,
    onToggleVisibility: () -> Unit,
    onCopyPassword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val consoleColors = ConsoleTheme.colors
    val extraction = (status as? ReaderStatus.Loaded)?.document?.extraction
    val foundPassword = extraction
        ?.takeIf { it.status == LegacyPasswordExtractor.ExtractionStatus.FOUND }
        ?.password
        .orEmpty()
    val hasPassword = foundPassword.isNotEmpty()

    val badgeColor: Color
    val badgeContainer: Color
    val badgeLabel: String
    when {
        status is ReaderStatus.Loading -> {
            badgeColor = MaterialTheme.colorScheme.primary
            badgeContainer = MaterialTheme.colorScheme.primaryContainer
            badgeLabel = stringResource(R.string.badge_reading)
        }
        status is ReaderStatus.Error -> {
            badgeColor = consoleColors.statusError
            badgeContainer = consoleColors.statusErrorContainer
            badgeLabel = stringResource(R.string.badge_error)
        }
        hasPassword -> {
            badgeColor = consoleColors.statusFound
            badgeContainer = consoleColors.statusFoundContainer
            badgeLabel = stringResource(R.string.badge_found)
        }
        status is ReaderStatus.Loaded -> {
            badgeColor = consoleColors.statusWarning
            badgeContainer = consoleColors.statusWarningContainer
            badgeLabel = stringResource(R.string.badge_no_password)
        }
        else -> {
            badgeColor = MaterialTheme.colorScheme.onSurfaceVariant
            badgeContainer = MaterialTheme.colorScheme.surfaceVariant
            badgeLabel = stringResource(R.string.badge_ready)
        }
    }

    val animatedBorder by animateColorAsState(
        targetValue = if (hasPassword) consoleColors.statusFound.copy(alpha = 0.55f)
        else consoleColors.cardBorder,
        animationSpec = spring(),
        label = "password_card_border"
    )

    val statusText = when (status) {
        ReaderStatus.Idle -> stringResource(R.string.status_idle)
        ReaderStatus.Loading -> stringResource(R.string.status_reading)
        is ReaderStatus.Error -> when (status.kind) {
            ErrorKind.CANNOT_OPEN -> status.detail ?: stringResource(R.string.error_cannot_open)
            ErrorKind.INVALID_FOLDER -> stringResource(R.string.error_invalid_folder)
            ErrorKind.NO_SET_FILES -> stringResource(R.string.error_no_set_files)
            ErrorKind.GENERIC -> status.detail ?: stringResource(R.string.error_generic)
        }
        is ReaderStatus.Loaded -> when (status.document.extraction.status) {
            LegacyPasswordExtractor.ExtractionStatus.FOUND -> stringResource(R.string.status_found)
            LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND ->
                when (status.document.extraction.failureReason) {
                    LegacyPasswordExtractor.FailureReason.EMPTY_FILE ->
                        stringResource(R.string.status_not_found_empty)
                    LegacyPasswordExtractor.FailureReason.HEADER_TOO_SHORT ->
                        stringResource(R.string.status_not_found_header)
                    LegacyPasswordExtractor.FailureReason.MISSING_NUL ->
                        stringResource(R.string.status_not_found_nul)
                    LegacyPasswordExtractor.FailureReason.EMPTY_DECODED ->
                        stringResource(R.string.status_not_found_decoded)
                    LegacyPasswordExtractor.FailureReason.PARSE_ERROR, null ->
                        stringResource(R.string.status_not_found_parse)
                }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, animatedBorder),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = stringResource(R.string.cd_password_status),
                        tint = if (hasPassword) consoleColors.statusFound else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.label_password),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeColor,
                            modifier = Modifier.size(7.dp)
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Recessed hardware LCD password display
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = consoleColors.displayRecessed,
                border = BorderStroke(1.dp, consoleColors.subtleDivider)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        AnimatedContent(
                            targetState = Triple(hasPassword, passwordVisible, foundPassword),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier.weight(1f),
                            label = "password_display_anim"
                        ) { (found, visible, value) ->
                            val displayText = when {
                                !found -> "—"
                                visible -> value
                                else -> "•".repeat(value.length.coerceAtLeast(4))
                            }
                            SelectionContainer {
                                Text(
                                    text = displayText,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (found && value.length > 14) 19.sp else 24.sp,
                                    letterSpacing = if (found && visible) 1.5.sp else 2.sp,
                                    color = if (found) consoleColors.statusFound
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.testTag("password_value_text")
                                )
                            }
                        }
                    }

                    if (hasPassword) {
                        IconButton(
                            onClick = onToggleVisibility,
                            modifier = Modifier.testTag("toggle_password_visibility_button")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff
                                else Icons.Rounded.Visibility,
                                contentDescription = stringResource(
                                    if (passwordVisible) R.string.btn_hide_password
                                    else R.string.btn_show_password
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (status is ReaderStatus.Error) consoleColors.statusError
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("status_message_text")
            )

            if (extraction != null && status is ReaderStatus.Loaded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = consoleColors.subtleDivider)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MetricItem(
                        label = stringResource(R.string.label_lines_read),
                        value = extraction.linesRead.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    MetricItem(
                        label = stringResource(R.string.label_encoding_meta),
                        value = if (extraction.offset >= 0) "L3:${extraction.offset}" else "—",
                        modifier = Modifier.weight(1f)
                    )
                    MetricItem(
                        label = stringResource(R.string.label_char_count),
                        value = if (hasPassword) "${foundPassword.length}" else "0",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (extraction.rawEncodedSlice.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_raw_slice),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = extraction.rawEncodedSlice,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = consoleColors.accentCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val copyBg by animateColorAsState(
                targetValue = if (copiedRecently && hasPassword) consoleColors.statusFound
                else MaterialTheme.colorScheme.primary,
                animationSpec = spring(),
                label = "copy_btn_bg"
            )

            Button(
                onClick = { onCopyPassword(foundPassword) },
                enabled = hasPassword,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = copyBg,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("copy_password_button")
            ) {
                Icon(
                    imageVector = if (copiedRecently && hasPassword) Icons.Rounded.Check
                    else Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_password),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (copiedRecently && hasPassword) R.string.btn_copied
                        else R.string.btn_copy_password
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
