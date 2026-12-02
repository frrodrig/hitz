@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.feature.profile.score

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import eus.hitz.core.designsystem.component.HitzScoreBadge
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTextStyles
import eus.hitz.core.domain.score.Milestone
import eus.hitz.core.domain.score.Score
import eus.hitz.core.domain.score.ScorePoint
import eus.hitz.feature.profile.R
import eus.hitz.feature.profile.resolve
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val HERO_BADGE = 72.dp
private val HERO_PADDING = 20.dp
private val BAR_HEIGHT = 12.dp
private val BAR_GAP = 3.dp
private val BAR_LEVEL_GAP = 4.dp
private val BAR_OUTER_CORNER = 6.dp
private val BAR_INNER_CORNER = 2.dp
private const val BAR_TRACK_ALPHA = 0.14f
private const val BAR_PLANNED_ALPHA = 0.07f
private val CHART_HEIGHT = 190.dp
private val LINE_WIDTH = 3.dp
private val DOT_RADIUS = 6.dp
private val DASH = floatArrayOf(10f, 8f)
private val BUTTON_ICON = 18.dp
private val CHART_INSET = 8.dp
private val GUIDE_WIDTH = 1.5.dp
private val LABEL_GAP = 2.dp
private val DOT_HALO = 2.dp

/**
 * The header of the score's details: the score, the CEFR level on the badge, the next milestone
 * and the way through all of them. The button under it opens the score's history ([onOpenHistory]).
 * The same build as the daily goal's header, so both details read as one family.
 */
@Composable
internal fun ScoreHero(score: Score, onOpenHistory: () -> Unit, modifier: Modifier = Modifier) {
    val spoken = stringResource(R.string.feature_profile_score_spoken, score.value, score.max)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = HERO_PADDING, vertical = HERO_PADDING),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md)) {
                Text(
                    text = score.value.toString(),
                    style = HitzTextStyles.heroNumeral,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                )
                Column(Modifier.weight(1f).padding(bottom = HitzSpacing.sm)) {
                    Text(
                        text = stringResource(R.string.feature_profile_score_of, score.max),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    Text(
                        text = stringResource(R.string.feature_profile_score_level_short, score.level),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HitzScoreBadge(size = HERO_BADGE, level = score.level, modifier = Modifier.align(Alignment.Top))
            }
            NextMilestone(score)
            MilestoneBar(score.milestones)
            HistoryButton(score.gainedThisWeek, onOpenHistory)
        }
    }
}

@Composable
private fun NextMilestone(score: Score) {
    val next = score.nextMilestone
    val section = next?.section
    if (next == null || section == null) {
        Text(
            text = stringResource(R.string.feature_profile_score_top, score.level),
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs)) {
        Text(
            text = stringResource(R.string.feature_profile_score_next_milestone).uppercase(),
            style = MaterialTheme.typography.labelMediumEmphasized,
        )
        Text(section.title.resolve(), style = MaterialTheme.typography.titleLargeEmphasized)
        val left = next.points - score.value
        val done = section.units.count { it.isDone }
        Text(
            text = pluralStringResource(R.plurals.feature_profile_score_points_left, left, left) + " " +
                stringResource(R.string.feature_profile_score_units_done, done, section.units.size),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * The scale split into its milestones, each segment filled as far as the learner got; the ones
 * still to be published are fainter. Under it, how many milestones each level has. Decorative for
 * TalkBack: the text above says where the learner is.
 */
@Composable
private fun MilestoneBar(milestones: List<Milestone>) {
    if (milestones.isEmpty()) return
    val fill = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onPrimaryContainer
    val levels = milestones.groupBy { it.level }
    Column(
        modifier = Modifier.clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
    ) {
        Row(Modifier.fillMaxWidth().height(BAR_HEIGHT)) {
            milestones.forEachIndexed { index, milestone ->
                val start = milestones.getOrNull(index - 1)?.points ?: 0
                val newLevel = index > 0 && milestones[index - 1].level != milestone.level
                if (index > 0) Spacer(Modifier.width(if (newLevel) BAR_GAP + BAR_LEVEL_GAP else BAR_GAP))
                val shape = RoundedCornerShape(
                    topStart = if (index == 0) BAR_OUTER_CORNER else BAR_INNER_CORNER,
                    bottomStart = if (index == 0) BAR_OUTER_CORNER else BAR_INNER_CORNER,
                    topEnd = if (index == milestones.lastIndex) BAR_OUTER_CORNER else BAR_INNER_CORNER,
                    bottomEnd = if (index == milestones.lastIndex) BAR_OUTER_CORNER else BAR_INNER_CORNER,
                )
                val alpha = if (milestone.section == null) BAR_PLANNED_ALPHA else BAR_TRACK_ALPHA
                Box(
                    Modifier
                        .weight((milestone.points - start).coerceAtLeast(1).toFloat())
                        .fillMaxHeight()
                        .clip(shape)
                        .background(track.copy(alpha = alpha)),
                ) {
                    if (milestone.progress > 0f) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(milestone.progress).background(fill))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            var previous = 0
            levels.entries.forEachIndexed { index, (level, inLevel) ->
                val span = (inLevel.last().points - previous).coerceAtLeast(1)
                previous = inLevel.last().points
                Text(
                    text = pluralStringResource(
                        R.plurals.feature_profile_score_bar_level,
                        inLevel.size,
                        inLevel.size,
                        level,
                    ),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(span.toFloat())
                        .padding(start = if (index > 0) BAR_LEVEL_GAP else 0.dp),
                )
            }
        }
    }
}

/** Opens the history: the points of the week when there are any, else a plain invitation. */
@Composable
private fun HistoryButton(gainedThisWeek: Int, onClick: () -> Unit) {
    val label = if (gainedThisWeek > 0) {
        pluralStringResource(R.plurals.feature_profile_score_week, gainedThisWeek, gainedThisWeek)
    } else {
        stringResource(R.string.feature_profile_score_open)
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .padding(start = HitzSpacing.sm + HitzSpacing.xxs, end = HitzSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
        ) {
            Icon(
                painter = painterResource(HitzIcons.TrendingUp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(BUTTON_ICON),
            )
            Text(label, style = MaterialTheme.typography.labelLargeEmphasized)
            Icon(
                painter = painterResource(HitzIcons.ChevronRight),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(BUTTON_ICON),
            )
        }
    }
}

/** A section title in the details, read as a heading by TalkBack. */
@Composable
internal fun DetailSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics { heading() },
    )
}

/** What the chart needs to draw a guide: where it is, its label and whether it was reached. */
private class Guide(val points: Int, val label: TextLayoutResult, val reached: Boolean, val reachedOn: Long?)

/** The chart's colours, read from the theme once. */
private class ChartColors(val line: Color, val ahead: Color, val axis: Color, val background: Color)

/**
 * The score over time, with the milestones as guides: the ones reached in the primary colour, with
 * a dot on the day they were reached, and the next one ahead. The line is decorative for TalkBack:
 * a sentence says where the score started and where it is now.
 */
@Composable
internal fun ScoreChart(score: Score, modifier: Modifier = Modifier) {
    val history = score.history
    val description = stringResource(
        R.string.feature_profile_score_chart_spoken,
        history.first().value,
        history.last().value,
    )
    val next = score.nextMilestone
    val top = (next?.points ?: score.max).coerceAtLeast(1)
    val measurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val guides = guides(score, measurer)
    val firstDay = measurer.measure(formatDay(history.first().epochDay), axisStyle)
    val today = measurer.measure(stringResource(R.string.feature_profile_score_today), axisStyle)
    val colors = ChartColors(
        line = MaterialTheme.colorScheme.primary,
        ahead = MaterialTheme.colorScheme.outlineVariant,
        axis = MaterialTheme.colorScheme.outline,
        background = MaterialTheme.colorScheme.surfaceContainerLow,
    )
    Canvas(
        modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        val inset = CHART_INSET.toPx()
        val left = inset
        val right = size.width - inset
        val chartTop = inset + (guides.firstOrNull()?.label?.size?.height ?: 0) + inset
        val bottom = size.height - today.size.height - inset
        val first = history.first().epochDay
        val days = (history.last().epochDay - first).coerceAtLeast(1)
        val y = { value: Int -> bottom - (bottom - chartTop) * value.coerceAtMost(top) / top }
        val x = { day: Long -> left + (right - left) * (day - first) / days }

        drawLine(colors.axis, Offset(left, bottom), Offset(right, bottom))
        guides.forEach { guide ->
            drawLine(
                color = if (guide.reached) colors.line else colors.ahead,
                start = Offset(left, y(guide.points)),
                end = Offset(right, y(guide.points)),
                strokeWidth = GUIDE_WIDTH.toPx(),
                pathEffect = PathEffect.dashPathEffect(DASH),
            )
            drawText(guide.label, topLeft = Offset(left, y(guide.points) - guide.label.size.height - LABEL_GAP.toPx()))
        }
        drawHistory(history, colors, x, y, left, right)
        guides.filter { it.reached && history.size > 1 }.forEach { guide ->
            guide.reachedOn?.let { day -> drawDot(colors, Offset(x(day), y(guide.points))) }
        }
        drawText(firstDay, topLeft = Offset(left, size.height - firstDay.size.height))
        drawText(today, topLeft = Offset(right - today.size.width, size.height - today.size.height))
    }
}

/** The milestones reached and the next one, with their labels measured for the chart. */
@Composable
private fun guides(score: Score, measurer: TextMeasurer): List<Guide> {
    val reachedStyle = MaterialTheme.typography.labelMediumEmphasized.copy(color = MaterialTheme.colorScheme.primary)
    val aheadStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val soon = stringResource(R.string.feature_profile_score_soon)
    return (score.milestones.filter { it.isReached } + listOfNotNull(score.nextMilestone)).map { milestone ->
        val name = "${milestone.points} · ${milestone.section?.title?.resolve() ?: soon}"
        Guide(
            points = milestone.points,
            label = measurer.measure(name, if (milestone.isReached) reachedStyle else aheadStyle),
            reached = milestone.isReached,
            reachedOn = milestone.reachedOn,
        )
    }
}

/** The score's line, ending in a dot today; a single day is drawn flat across. */
private fun DrawScope.drawHistory(
    history: List<ScorePoint>,
    colors: ChartColors,
    x: (Long) -> Float,
    y: (Int) -> Float,
    left: Float,
    right: Float,
) {
    val first = history.first()
    val path = Path().apply {
        moveTo(if (history.size == 1) left else x(first.epochDay), y(first.value))
        history.drop(1).forEach { point -> lineTo(x(point.epochDay), y(point.value)) }
        if (history.size == 1) lineTo(right, y(first.value))
    }
    drawPath(path, colors.line, style = Stroke(LINE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawDot(colors, Offset(right, y(history.last().value)))
}

private fun DrawScope.drawDot(colors: ChartColors, center: Offset) {
    drawCircle(colors.background, DOT_RADIUS.toPx() + DOT_HALO.toPx(), center)
    drawCircle(colors.line, DOT_RADIUS.toPx(), center)
}

/** [epochDay] as a short date in the app's language, such as "4 nov". */
@Composable
internal fun formatDay(epochDay: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, "dMMM")
    return DateTimeFormatter.ofPattern(pattern, locale).format(LocalDate.ofEpochDay(epochDay))
}
