package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ConsoleTheme

@Composable
fun ConsoleHeader(
    isPlatformCharset: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val consoleColors = ConsoleTheme.colors
    val charsetText = if (isPlatformCharset) {
        stringResource(R.string.charset_platform)
    } else {
        stringResource(R.string.charset_embedded)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                SynthLogoBadge()
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onToggleTheme,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("toggle_theme_button")
            ) {
                Icon(
                    imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, consoleColors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = consoleColors.accentCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.charset_badge_prefix)} ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = charsetText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = consoleColors.statusFound,
                    modifier = Modifier.size(7.dp)
                ) {}
            }
        }
    }
}

@Composable
private fun SynthLogoBadge(modifier: Modifier = Modifier) {
    val logoCd = stringResource(R.string.cd_app_logo)
    val primaryColor = MaterialTheme.colorScheme.primary
    val emeraldColor = ConsoleTheme.colors.statusFound

    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = logoCd }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                ),
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
            )
            // LCD top bar
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(w * 0.18f, h * 0.20f),
                size = Size(w * 0.48f, h * 0.12f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
            // LED dot
            drawCircle(
                color = emeraldColor,
                radius = w * 0.06f,
                center = Offset(w * 0.76f, h * 0.26f)
            )
            // White keys bed
            val keysTop = h * 0.40f
            val keysHeight = h * 0.42f
            val keysLeft = w * 0.18f
            val keysWidth = w * 0.64f
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(keysLeft, keysTop),
                size = Size(keysWidth, keysHeight),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // Key dividers
            val whiteKeyW = keysWidth / 4f
            for (i in 1..3) {
                val x = keysLeft + whiteKeyW * i
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = Offset(x, keysTop),
                    end = Offset(x, keysTop + keysHeight),
                    strokeWidth = w * 0.02f
                )
            }
            // Black sharp keys
            val blackW = whiteKeyW * 0.56f
            val blackH = keysHeight * 0.58f
            for (i in 1..3) {
                val left = keysLeft + whiteKeyW * i - blackW / 2f
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(left, keysTop),
                    size = Size(blackW, blackH),
                    cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                )
            }
        }
    }
}
