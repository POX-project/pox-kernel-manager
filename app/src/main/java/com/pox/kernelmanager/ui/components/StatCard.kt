package com.pox.kernelmanager.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import com.pox.kernelmanager.ui.theme.liveColor
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import com.pox.kernelmanager.ui.theme.IconShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.theme.PoxCard

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    onClick: (() -> Unit)? = null
) {
    val spec = LocalThemeSpec.current
    val align = if (spec.centerTiles) Alignment.CenterHorizontally else Alignment.Start
    PoxCard(
        onClick = onClick,
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = align
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (spec.centerTiles) Arrangement.Center else Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (spec.centerTiles) Modifier else Modifier.weight(1f)
                )
                if (spec.tileIcons) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = when (spec.iconShape) {
                            IconShape.CIRCLE -> CircleShape
                            IconShape.SQUARE -> RectangleShape
                            IconShape.SOFT -> RoundedCornerShape(10.dp)
                        },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            var fit by remember(value, spec) { mutableFloatStateOf(1f) }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = (spec.valueSize * fit).sp, lineHeight = (spec.valueSize * 1.25f).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                onTextLayout = { if (it.hasVisualOverflow && fit > 0.5f) fit *= 0.92f }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (progress != null && spec.tileBars) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(spec.barThickness.dp)
                        .clip(RoundedCornerShape(if (spec.corner > 0f) 50 else 0))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight()
                            .background(liveColor())
                    )
                }
            }
        }
    }
}
