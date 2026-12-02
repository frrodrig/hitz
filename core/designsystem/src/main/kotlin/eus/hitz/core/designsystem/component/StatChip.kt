@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eus.hitz.core.designsystem.R
import eus.hitz.core.designsystem.preview.HitzPreviews
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTheme

/** Sized in sp so the icon grows with the font scale, like the chip's text. */
private val CHIP_ICON = 20.sp
private val CHIP_MIN_HEIGHT = 40.dp
private val CHIP_START = 10.dp
private val CHIP_END = 14.dp

/** The badge's letters take this share of its size. */
private const val BADGE_TEXT_SHARE = 0.3f

/**
 * A figure in the top bar that opens its details: the score or today's goal. Both share this
 * pill so they read as a pair; [icon] is the details' header in small, so the chip says where it
 * leads. TalkBack reads [description] and announces [actionLabel] as the action.
 */
@Composable
fun HitzStatChip(
    text: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (size: Dp) -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            this.onClick(label = actionLabel) {
                onClick()
                true
            }
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = CHIP_MIN_HEIGHT)
                .padding(start = CHIP_START, end = CHIP_END),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
        ) {
            icon(with(LocalDensity.current) { CHIP_ICON.toDp() })
            Text(text = text, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
        }
    }
}

/** The score in the top bar: its badge and points. Tapping it opens the score's details. */
@Composable
fun HitzScoreChip(score: Int, max: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    HitzStatChip(
        text = stringResource(R.string.core_designsystem_score_short, score),
        description = stringResource(R.string.core_designsystem_score, score, max),
        actionLabel = stringResource(R.string.core_designsystem_score_open),
        onClick = onClick,
        modifier = modifier,
    ) { size -> HitzScoreBadge(size = size) }
}

/**
 * The score's badge: a cookie shape in the primary colour, with the CEFR [level] inside when
 * there is room for it (the details' header). Decorative: the text next to it says the same.
 */
@Composable
fun HitzScoreBadge(size: Dp, modifier: Modifier = Modifier, level: String? = null) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (level != null) {
            Text(
                text = level,
                style = MaterialTheme.typography.titleLargeEmphasized.copy(
                    fontSize = with(LocalDensity.current) { (size * BADGE_TEXT_SHARE).toSp() },
                ),
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@HitzPreviews
@Composable
private fun HitzStatChipPreview() {
    HitzTheme {
        Surface {
            Row(Modifier.padding(HitzSpacing.sm), horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm)) {
                HitzScoreChip(score = 12, max = 44, onClick = {})
                HitzDailyGoalChip(minutesDone = 7, goalMinutes = 10, onClick = {})
                HitzScoreBadge(size = 72.dp, level = "A1")
            }
        }
    }
}
