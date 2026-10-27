package com.fileflow.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fileflow.app.ui.theme.monoStyle
import com.fileflow.app.ui.theme.sectionLabelStyle

/**
 * A small action that sits inside a row of text — "View all", "Rescan",
 * "Clear missing".
 *
 * These were plain `Text` widgets with a click modifier, which gave them a touch
 * height of about twenty-four pixels: legible, and reliably missed by a thumb.
 * The rule is that anything tappable is at least 48dp, and a link among
 * metadata does not need to *look* that big — [minimumInteractiveComponentSize]
 * expands the touch target without changing the layout, so the row keeps its
 * rhythm and the finger still lands.
 *
 * One component rather than five: the values used to be eight, six and four dp
 * of padding with two different corner radii, which is what happens when the
 * same idea is rewritten in each file that needs it.
 */
@Composable
fun InlineAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    style: TextStyle = MaterialTheme.typography.labelLarge,
) {
    Text(
        text = text,
        style = style,
        color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = sectionLabelStyle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/** A text tab with a 2dp underline. Used where a row of pills would be noise. */
@Composable
fun FilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedLine = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .drawBehind {
                if (selected) {
                    drawLine(
                        color = selectedLine,
                        start = androidx.compose.ui.geometry.Offset(0f, size.height),
                        end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}

/**
 * The picture an empty screen shows.
 *
 * A line drawing rather than a gradient tile: two offset sheets and one framed
 * glyph, all taking their colour from the theme. It draws once and holds still;
 * the point is direction, not decoration.
 */
@Composable
private fun EmptyArt(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val settle by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "settle",
    )
    val fade by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "fade",
    )

    Box(
        modifier = modifier.size(width = 148.dp, height = 116.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset(x = (-14).dp, y = 4.dp)
                .size(width = 56.dp, height = 72.dp)
                .graphicsLayer {
                    rotationZ = -9f * settle
                    alpha = fade * 0.8f
                    scaleX = 0.94f + 0.06f * settle
                    scaleY = 0.94f + 0.06f * settle
                }
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(8.dp),
                )
        )
        Box(
            modifier = Modifier
                .offset(x = 14.dp, y = 2.dp)
                .size(width = 56.dp, height = 72.dp)
                .graphicsLayer {
                    rotationZ = 8f * settle
                    alpha = fade * 0.8f
                    scaleX = 0.94f + 0.06f * settle
                    scaleY = 0.94f + 0.06f * settle
                }
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(8.dp),
                )
        )
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = 0.9f + 0.1f * settle
                    scaleY = 0.9f + 0.1f * settle
                }
                .size(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(10.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EmptyArt(icon = icon)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        action?.invoke()
    }
}

@Composable
fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = monoStyle(size = 12.sp, weight = FontWeight.Medium, letterSpacing = 0.9.sp, lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = monoStyle(size = 15.sp, weight = FontWeight.Medium, lineHeight = 20.sp),
            color = accent ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A quiet bounded surface for grouped controls and summaries.
 *
 * Deliberately not every section: Home, Settings and the file lists are flat.
 * This exists for the places that genuinely need a boundary, and stays at the
 * low end of the radius scale so it never reads as a bubble.
 */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    flat: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = if (flat) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (flat) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            )
        },
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
        ) {
            Column(content = content)
        }
    }
}

/** A feature entry point as an editorial strip, not a pastel card. */
@Composable
fun FeatureBanner(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.7f))
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    extra: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(14.dp),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
                extra?.invoke()
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        com.fileflow.app.R.string.action_cancel
                    )
                )
            }
        },
    )
}

/**
 * What a list shows before it has anything to show.
 *
 * A blank body while data arrives reads as an empty list, which for the starred
 * files and the change journal said exactly the wrong thing — "you have
 * nothing" instead of "one moment".
 */
@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary,
        )
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Progress, as its own card.
 *
 * It used to be a grey box dropped inside whatever card it belonged to, which
 * on the home screen meant the storage figures and the scan progress stacked on
 * top of each other. It is now a card with a settled hierarchy — what is
 * happening, how far along, and a way out.
 *
 * [elevated] is for the one copy that floats over other screens: opaque and
 * shadowed, so nothing underneath reads through it.
 */
@Composable
fun ProgressPanel(
    title: String,
    detail: String?,
    fraction: Float?,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
    elevated: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (elevated) scheme.surfaceContainerHigh else Color.Transparent,
        shadowElevation = if (elevated) 10.dp else 0.dp,
        border = if (elevated) null else BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = scheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (detail != null) {
                        Text(
                            text = detail,
                            style = monoStyle(size = 13.sp, lineHeight = 17.sp),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (fraction != null) {
                    Text(
                        text = "${(fraction.coerceIn(0f, 1f) * 100).toInt()}%",
                        style = monoStyle(size = 13.sp, weight = FontWeight.Medium),
                        color = scheme.primary,
                    )
                }
                if (onCancel != null) {
                    TextButton(onClick = onCancel) {
                        Text(
                            androidx.compose.ui.res.stringResource(
                                com.fileflow.app.R.string.op_cancel
                            )
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { fraction?.coerceIn(0f, 1f) ?: 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = scheme.primary,
                trackColor = scheme.surfaceVariant,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
fun StorageBar(
    usedBytes: Long,
    totalBytes: Long,
    modifier: Modifier = Modifier,
    segments: List<Pair<Color, Float>> = emptyList(),
) {
    val fraction = if (totalBytes > 0) {
        (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (segments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                segments.forEach { (color, weight) ->
                    Box(
                        modifier = Modifier
                            .weight(weight.coerceAtLeast(0.001f))
                            .height(8.dp)
                            .background(color),
                    )
                }
            }
        }
    }
}

@Composable
fun SelectableRow(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        } else {
            Color.Transparent
        },
        shape = RoundedCornerShape(4.dp),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionDot(selected)
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) { content() }
        }
    }
}

@Composable
fun SelectionDot(selected: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(20.dp), contentAlignment = Alignment.Center) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label.uppercase(),
            style = monoStyle(size = 13.sp, weight = FontWeight.Medium, letterSpacing = 0.8.sp, lineHeight = 18.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Medium else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * A row in the storage analyzer: an icon tile, the name, a proportional bar and
 * the size. Used for folders, for the category breakdown and for large files,
 * so one glance reads the same way everywhere in the screen.
 *
 * [selectable] turns the trailing chevron into a selection dot and lets
 * [onLongClick] pick the row up: long-press starts a bulk selection, a tap in
 * that mode ticks the row instead of opening it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UsageRow(
    name: String,
    subtitle: String,
    sizeLabel: String,
    fraction: Float,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    typeLabel: String? = null,
    showChevron: Boolean = false,
    muted: Boolean = false,
    selected: Boolean = false,
    selectable: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                } else {
                    Color.Transparent
                },
            )
            .then(
                when {
                    onClick != null && onLongClick != null -> Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    onClick != null -> Modifier.clickable(onClick = onClick)
                    else -> Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = if (muted) 0.06f else 0.09f)),
            contentAlignment = Alignment.Center,
        ) {
            if (typeLabel != null) {
                Text(
                    text = typeLabel,
                    style = monoStyle(size = 11.sp, weight = FontWeight.Medium, letterSpacing = 0.3.sp, lineHeight = 15.sp),
                    color = if (muted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        accent
                    },
                    maxLines = 1,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (muted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        accent
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = sizeLabel,
                    style = monoStyle(size = 13.sp, weight = FontWeight.Medium, lineHeight = 18.sp),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(accent.copy(alpha = 0.85f)),
                )
            }
            Text(
                text = subtitle,
                style = monoStyle(size = 13.sp, lineHeight = 17.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selectable) {
            Spacer(Modifier.width(4.dp))
            SelectionDot(selected)
        } else if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Where you are, and the way back up — a mono path, not a row of chips. */
@Composable
fun BreadcrumbBar(
    segments: List<Pair<String, String>>,
    onJump: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        segments.forEachIndexed { index, (name, path) ->
            if (index > 0) {
                Text(
                    text = "/",
                    style = monoStyle(size = 13.sp, lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
            val isLast = index == segments.lastIndex
            Text(
                text = name,
                style = monoStyle(
                    size = 13.sp,
                    weight = if (isLast) FontWeight.Medium else FontWeight.Normal,
                    letterSpacing = 0.2.sp,
                    lineHeight = 18.sp,
                ),
                color = if (isLast) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                modifier = if (isLast) {
                    Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                } else {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onJump(path) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                },
            )
        }
    }
}
