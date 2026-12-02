@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import eus.hitz.core.designsystem.R
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.preview.HitzPreviews
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTheme

/**
 * Today's progress towards the daily goal as a ring, with a check mark once the goal is met. The
 * ring is plain: only the lesson's progress, which is under way, waves. [progress] can go over 1;
 * the ring stays full. Its colour is [color], the secondary one by default: the colour of keeping
 * at it, as on the path's travelled stretch.
 */
@Composable
fun HitzDailyGoalRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    color: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val done = progress >= 1f
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.size(size),
            color = if (done) HitzTheme.extendedColors.success.color else color,
            trackColor = trackColor,
            strokeWidth = (size * RING_STROKE_SHARE).coerceIn(RING_MIN_STROKE, RING_MAX_STROKE),
            gapSize = 0.dp,
        )
        if (done) {
            Icon(
                painter = painterResource(HitzIcons.Check),
                contentDescription = null,
                tint = HitzTheme.extendedColors.success.color,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

private const val RING_STROKE_SHARE = 0.12f
private val RING_MIN_STROKE = 3.dp
private val RING_MAX_STROKE = 9.dp

/**
 * Today's goal in the top bar: the ring and the minutes done out of the goal, in the same pill as
 * the score ([HitzStatChip]). Tapping it opens the daily goal's details.
 */
@Composable
fun HitzDailyGoalChip(
    minutesDone: Int,
    goalMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (goalMinutes <= 0) 0f else minutesDone.toFloat() / goalMinutes
    HitzStatChip(
        text = stringResource(R.string.core_designsystem_daily_goal_short, minutesDone, goalMinutes),
        description = stringResource(R.string.core_designsystem_daily_goal, minutesDone, goalMinutes),
        actionLabel = stringResource(R.string.core_designsystem_daily_goal_open),
        onClick = onClick,
        modifier = modifier,
    ) { size -> HitzDailyGoalRing(progress, size = size) }
}

@HitzPreviews
@Composable
private fun HitzDailyGoalPreview() {
    HitzTheme {
        Surface {
            Row(Modifier.padding(HitzSpacing.sm), horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md)) {
                HitzDailyGoalChip(minutesDone = 6, goalMinutes = 10, onClick = {})
                HitzDailyGoalChip(minutesDone = 12, goalMinutes = 10, onClick = {})
                HitzDailyGoalRing(0.35f, size = 64.dp)
            }
        }
    }
}
