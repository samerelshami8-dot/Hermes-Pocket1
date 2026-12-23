package com.hermes.android.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.res.stringResource
import com.hermes.android.R
import com.hermes.android.ui.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.android.ui.design.HxSpace
import com.hermes.android.ui.viewmodel.ModelOption

// Rows shared by the pages of ModelPickerSheet.

internal fun providerLabel(model: ModelOption): String = model.providerName.ifBlank { model.provider }

/**
 * Claude-style sheet colours (open-ui 2084): a warm grey sheet with the rows
 * on raised cards. Day: sheet #F4F4F2, cards #FCFCFC, hairlines #E8E6E2.
 * Night: sheet #1C1C1E, cards #2C2C2E, hairlines #3A3A3C.
 */
internal object ClaudeSheet {
    val sheetDay = Color(0xFFF4F4F2)
    val cardDay = Color(0xFFFCFCFC)
    val lineDay = Color(0xFFE8E6E2)
    val sheetNight = Color(0xFF1C1C1E)
    val cardNight = Color(0xFF2C2C2E)
    val lineNight = Color(0xFF3A3A3C)
    val cardRadius = 20.dp
    val rowInset = 20.dp
}

@Composable
internal fun isDarkSheet(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
internal fun sheetColor(): Color = if (isDarkSheet()) ClaudeSheet.sheetNight else ClaudeSheet.sheetDay

@Composable
private fun cardColor(): Color = if (isDarkSheet()) ClaudeSheet.cardNight else ClaudeSheet.cardDay

@Composable
private fun lineColor(): Color = if (isDarkSheet()) ClaudeSheet.lineNight else ClaudeSheet.lineDay

/** Where a row sits in its card: decides the rounded corners and the hairline above it. */
internal enum class CellPos { Single, First, Middle, Last }

internal fun cellPos(index: Int, count: Int): CellPos = when {
    count <= 1 -> CellPos.Single
    index == 0 -> CellPos.First
    index == count - 1 -> CellPos.Last
    else -> CellPos.Middle
}

/** One row of a grouped card: its slice of the card's rounded shape, and an inset hairline between rows. */
@Composable
private fun Modifier.groupedCell(pos: CellPos): Modifier {
    val r = ClaudeSheet.cardRadius
    val shape = when (pos) {
        CellPos.Single -> RoundedCornerShape(r)
        CellPos.First -> RoundedCornerShape(topStart = r, topEnd = r)
        CellPos.Middle -> RoundedCornerShape(0.dp)
        CellPos.Last -> RoundedCornerShape(bottomStart = r, bottomEnd = r)
    }
    val line = lineColor()
    val divider = pos == CellPos.Middle || pos == CellPos.Last
    return this
        .fillMaxWidth()
        .clip(shape)
        .background(cardColor())
        .then(
            if (divider) {
                Modifier.drawBehind {
                    val inset = ClaudeSheet.rowInset.toPx()
                    val rtl = layoutDirection == LayoutDirection.Rtl
                    drawLine(
                        color = line,
                        start = Offset(if (rtl) 0f else inset, 0f),
                        end = Offset(if (rtl) size.width - inset else size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            } else {
                Modifier
            },
        )
}

/** The bare row inside a cell: 20 dp sides, 52 dp tall at least, 17 sp title. */
@Composable
private fun CellRow(
    pos: CellPos,
    onClick: () -> Unit,
    title: @Composable () -> Unit,
    subtitle: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .groupedCell(pos)
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(start = ClaudeSheet.rowInset, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            title()
            subtitle?.invoke()
        }
        trailing()
    }
}

@Composable
private fun CellTitle(text: String, emphasized: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
        fontWeight = if (emphasized) FontWeight.Medium else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CellSubtitle(text: String, warning: Boolean = false, lines: Int = 1) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (warning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp),
    )
}

/** Claude's trailing tick: the accent, only on the chosen row. */
@Composable
private fun TrailingCheck(selected: Boolean) {
    Icon(
        Icons.Default.Check,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp).size(22.dp),
    )
}

@Composable
internal fun SelectedMark(selected: Boolean) {
    Icon(
        Icons.Default.Check,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
    )
}

/**
 * Sheet header as in Claude: a round raised back button on the start side and
 * the title centred over the whole width, so it stays put between pages.
 */
@Composable
internal fun SheetHeader(title: String, onBack: (() -> Unit)?) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = HxSpace.sm),
        contentAlignment = Alignment.Center,
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
                    .clip(CircleShape)
                    .background(cardColor())
                    .clickable(onClickLabel = stringResource(R.string.back), onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 56.dp),
        )
    }
}

@Composable
internal fun SheetSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = ClaudeSheet.rowInset, top = HxSpace.lg, bottom = HxSpace.sm),
    )
}

/** Footnote under a card, as Claude's "Higher effort means…" line. */
@Composable
internal fun SheetHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = ClaudeSheet.rowInset, end = ClaudeSheet.rowInset, top = HxSpace.sm, bottom = HxSpace.xs),
    )
}

/** A plain choice row (Automatic, an effort level): title, optional line, tick when chosen. */
@Composable
internal fun ChoiceRow(
    title: String,
    selected: Boolean,
    pos: CellPos,
    subtitle: String? = null,
    badge: String? = null,
    onClick: () -> Unit,
) {
    CellRow(
        pos = pos,
        onClick = onClick,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CellTitle(title)
                if (badge != null) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(lineColor())
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        },
        subtitle = subtitle?.let { { CellSubtitle(it, lines = 2) } },
        trailing = { TrailingCheck(selected) },
    )
}

@Composable
internal fun NavRow(
    title: String,
    value: String?,
    highlighted: Boolean = false,
    subtitle: String? = null,
    subtitleWarning: Boolean = false,
    pos: CellPos = CellPos.Single,
    onClick: () -> Unit,
) {
    CellRow(
        pos = pos,
        onClick = onClick,
        title = { CellTitle(title, emphasized = highlighted) },
        subtitle = subtitle?.let { { CellSubtitle(it, warning = subtitleWarning, lines = 2) } },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (highlighted) {
                    Box(
                        Modifier
                            .padding(end = 8.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                if (value != null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )
            }
        },
    )
}

@Composable
internal fun ModelRow(
    model: ModelOption,
    subtitle: String?,
    selected: Boolean,
    starred: Boolean,
    starEnabled: Boolean,
    pos: CellPos = CellPos.Single,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
) {
    CellRow(
        pos = pos,
        onClick = onClick,
        title = { CellTitle(model.modelId) },
        subtitle = subtitle?.let { { CellSubtitle(it) } },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrailingCheck(selected)
                IconButton(onClick = onToggleStar, enabled = starEnabled, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (starred) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (starred) stringResource(R.string.unstar) else stringResource(R.string.star),
                        tint = when {
                            starred -> Color(0xFFF5B400)
                            starEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    )
}

/**
 * One line for a provider's login limits: "Session 42% · Weekly 18%", plus when the fullest
 * window resets; "Limited until …" when the whole login is out. Null when Hermes sent none.
 */
@Composable
internal fun usageLine(option: ModelOption): String? {
    option.limitedUntil?.let { until ->
        return stringResource(R.string.usage_limited_until, usageTime(until) ?: until)
    }
    if (option.usage.isEmpty()) return null
    val gauges = option.usage.joinToString(" · ") { "${it.label} ${it.usedPercent}%" }
    val fullest = option.usage.maxBy { it.usedPercent }
    val reset = fullest.resetsAt?.let(::usageTime) ?: return gauges
    return gauges + " · " + stringResource(R.string.usage_resets_at, reset)
}

/** An ISO instant as the phone's local time; with the date when it isn't today. */
private fun usageTime(iso: String): String? = try {
    val at = java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault())
    val today = java.time.LocalDate.now()
    val pattern = if (at.toLocalDate() == today) "HH:mm" else "d MMM HH:mm"
    at.format(java.time.format.DateTimeFormatter.ofPattern(pattern))
} catch (e: java.time.format.DateTimeParseException) {
    null
}
