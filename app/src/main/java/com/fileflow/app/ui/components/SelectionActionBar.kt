package com.fileflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fileflow.app.ui.theme.LocalDockColors
import com.fileflow.app.ui.theme.monoStyle

data class SelectionAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
)

/**
 * The bar that appears once something is selected.
 *
 * Replacing the stacked "Cancel / Delete" buttons: those were two full-width
 * Material buttons fighting for the same weight, which is the single most
 * generic thing a screen can do. Icons with labels sit on one line, the count
 * and size get their own line above, and a hairline separates the bar from the
 * list so it reads as a shelf rather than a floating afterthought.
 */
@Composable
fun SelectionActionBar(
    title: String,
    subtitle: String?,
    actions: List<SelectionAction>,
    modifier: Modifier = Modifier,
) {
    val dock = LocalDockColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = dock.background,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
    ) {
        Column {
            HorizontalDivider(color = dock.rule)
            if (actions.size <= 2) {
                // One or two verbs do not need a shelf of their own. Stacking a
                // caption over a centred tile left most of a tall bar empty and
                // pushed the list up for nothing; here the caption and the
                // actions share one line.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Caption(title = title, subtitle = subtitle, modifier = Modifier.weight(1f))
                    actions.forEach { action ->
                        ActionTile(action, compact = true)
                    }
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Caption(title = title, subtitle = subtitle)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        actions.forEach { action ->
                            ActionTile(action)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Caption(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val dock = LocalDockColors.current
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = dock.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = monoStyle(size = 13.sp, lineHeight = 17.sp),
                color = dock.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActionTile(action: SelectionAction, compact: Boolean = false) {
    val dock = LocalDockColors.current
    val tint = if (action.destructive) Color(0xFFE0715F) else dock.content
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = action.onClick)
            .padding(
                horizontal = if (compact) 9.dp else 12.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(if (compact) 18.dp else 19.dp),
        )
        Text(
            text = action.label,
            style = monoStyle(size = 12.sp, weight = FontWeight.Medium, letterSpacing = 0.4.sp, lineHeight = 16.sp),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
