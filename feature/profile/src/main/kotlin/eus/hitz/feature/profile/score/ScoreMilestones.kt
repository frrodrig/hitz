@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.feature.profile.score

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.raisedSurface
import eus.hitz.core.domain.score.Milestone
import eus.hitz.core.domain.score.MilestoneSection
import eus.hitz.core.domain.score.Score
import eus.hitz.core.domain.score.ScoreRules
import eus.hitz.feature.profile.R
import eus.hitz.feature.profile.resolve

private val RAIL_WIDTH = 44.dp
private val RAIL_LINE = 4.dp
private val NODE_SIZE = 40.dp
private val NODE_BORDER = 3.dp
private val LEVEL_MARK = 16.dp
private val HERE_DOT = 16.dp
private val HERE_HALO = 6.dp
private val ROW_GAP = 18.dp
private val LEVEL_MARK_CORNER = 4.dp
private val CHECK_SIZE = 18.dp
private val LOCK_SIZE = 16.dp
private val PILL_VERTICAL = 6.dp
private const val HALF_TURN = 180f
private const val DIAMOND = 45f

/** What a row of the milestones' rail stands for. */
private sealed interface RailRow {
    data class Level(val level: String, val reached: Boolean) : RailRow

    /** Where the learner is: just before the next milestone. */
    data class Here(val score: Int) : RailRow

    data class Stage(val milestone: Milestone, val isNext: Boolean) : RailRow
}

/**
 * The milestones as a rail: one stage per section, grouped by CEFR level, with the learner's place
 * on it. The milestones reached open to show everything their units taught ([expanded] is the
 * points of the open one, or null); the next one says what is left; the rest wait, locked.
 */
@Composable
internal fun MilestoneRail(
    score: Score,
    expanded: Int?,
    onToggle: (points: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val next = score.nextMilestone
    val rows = buildList {
        var level: String? = null
        score.milestones.forEach { milestone ->
            if (milestone.level != level) {
                level = milestone.level
                add(RailRow.Level(milestone.level, reached = score.value >= ScoreRules.bottom(milestone.level)))
            }
            if (milestone == next) add(RailRow.Here(score.value))
            add(RailRow.Stage(milestone, isNext = milestone == next && milestone.section != null))
        }
    }
    val here = rows.indexOfFirst { it is RailRow.Here }.let { if (it < 0) rows.size else it }
    val travelled = MaterialTheme.colorScheme.primary
    val ahead = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        rows.forEachIndexed { index, row ->
            RailItem(
                above = if (index == 0) Color.Transparent else if (index <= here) travelled else ahead,
                below = if (index == rows.lastIndex) Color.Transparent else if (index < here) travelled else ahead,
                lineTop = if (row is RailRow.Level) LEVEL_MARK else NODE_SIZE / 2,
                node = { RailNode(row) },
            ) {
                when (row) {
                    is RailRow.Level -> LevelHeader(row.level)
                    is RailRow.Here -> HereLabel(row.score)
                    is RailRow.Stage -> when {
                        row.milestone.isReached -> ReachedStage(
                            milestone = row.milestone,
                            expanded = expanded == row.milestone.points,
                            onToggle = { onToggle(row.milestone.points) },
                        )
                        row.isNext -> NextStage(row.milestone, score.value)
                        else -> LockedStage(row.milestone)
                    }
                }
            }
        }
    }
}

/** A row of the rail: its line, cut at [lineTop] where the [node] sits, and what it stands for. */
@Composable
private fun RailItem(
    above: Color,
    below: Color,
    lineTop: Dp,
    node: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = RAIL_WIDTH.toPx() / 2
                val cut = lineTop.toPx()
                val stroke = RAIL_LINE.toPx()
                drawLine(above, Offset(x, 0f), Offset(x, cut), stroke)
                drawLine(below, Offset(x, cut), Offset(x, size.height), stroke)
            },
        horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md),
    ) {
        Box(Modifier.width(RAIL_WIDTH), contentAlignment = Alignment.TopCenter) { node() }
        Box(Modifier.weight(1f).padding(bottom = ROW_GAP)) { content() }
    }
}

@Composable
private fun RailNode(row: RailRow) {
    val scheme = MaterialTheme.colorScheme
    when (row) {
        is RailRow.Level -> Box(
            Modifier
                .padding(top = LEVEL_MARK - HERE_DOT / 2)
                .size(HERE_DOT)
                .rotate(DIAMOND)
                .levelMark(if (row.reached) scheme.primary else scheme.outlineVariant),
        )
        is RailRow.Here -> Box(
            Modifier
                .padding(top = NODE_SIZE / 2 - HERE_DOT / 2)
                .size(HERE_DOT)
                .drawBehind {
                    drawCircle(scheme.primaryContainer, radius = size.minDimension / 2 + HERE_HALO.toPx())
                    drawCircle(scheme.primary)
                },
        )
        is RailRow.Stage -> {
            val milestone = row.milestone
            val (container, content) = when {
                milestone.isReached -> scheme.primary to scheme.onPrimary
                row.isNext -> scheme.surface to scheme.primary
                else -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .size(NODE_SIZE)
                    .clearAndSetSemantics {}
                    .then(if (row.isNext) Modifier.border(NODE_BORDER, scheme.primary, CircleShape) else Modifier)
                    .drawBehind { drawCircle(container) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = milestone.points.toString(),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = content,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** A small rounded square in [color], turned into a diamond by the caller. */
private fun Modifier.levelMark(color: Color): Modifier = drawBehind {
    drawRoundRect(color, cornerRadius = CornerRadius(LEVEL_MARK_CORNER.toPx()))
}

@Composable
private fun LevelHeader(level: String) {
    Column(Modifier.padding(top = HitzSpacing.xs), verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs)) {
        Text(
            text = stringResource(R.string.feature_profile_score_level_title, level),
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(
                R.string.feature_profile_score_level_points,
                ScoreRules.bottom(level).let { if (it == 0) 0 else it + 1 },
                ScoreRules.top(level),
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HereLabel(score: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
        Text(
            text = pluralStringResource(R.plurals.feature_profile_score_here, score, score),
            style = MaterialTheme.typography.labelLargeEmphasized,
            modifier = Modifier
                .defaultMinSize(minHeight = NODE_SIZE)
                .padding(horizontal = HitzSpacing.lg, vertical = HitzSpacing.sm + HitzSpacing.xxs),
        )
    }
}

/** A milestone reached: its name and what it means; a tap shows or hides its units' goals. */
@Composable
private fun ReachedStage(milestone: Milestone, expanded: Boolean, onToggle: () -> Unit) {
    val section = milestone.section ?: return
    val rotation by animateFloatAsState(
        targetValue = if (expanded) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>(),
        label = "chevron",
    )
    val spoken = stringResource(
        R.string.feature_profile_score_milestone_spoken,
        milestone.points,
        section.title.resolve(),
        section.description.resolve(),
    )
    val state = stringResource(
        if (expanded) {
            R.string.feature_profile_score_milestone_open
        } else {
            R.string.feature_profile_score_milestone_closed
        },
    )
    val action = stringResource(
        if (expanded) {
            R.string.feature_profile_score_milestone_hide
        } else {
            R.string.feature_profile_score_milestone_show
        },
    )
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)
                .clearAndSetSemantics {
                    contentDescription = spoken
                    stateDescription = state
                }
                .padding(vertical = HitzSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
        ) {
            StageText(section, Modifier.weight(1f))
            Icon(
                painter = painterResource(HitzIcons.ExpandMore),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HitzSpacing.xxs).rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()) +
                fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec<Float>()),
            exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()) +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec<Float>()),
        ) {
            UnitGoals(section, Modifier.padding(top = HitzSpacing.sm))
        }
    }
}

@Composable
private fun StageText(section: MilestoneSection, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs)) {
        Text(section.title.resolve(), style = MaterialTheme.typography.titleMediumEmphasized, color = color)
        Text(
            text = section.description.resolve(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Everything the units of a milestone's section taught, unit by unit. */
@Composable
private fun UnitGoals(section: MilestoneSection, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(HitzSpacing.md + HitzSpacing.xxs),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.md),
        ) {
            section.units.forEach { unit ->
                Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs)) {
                    Text(unit.title.resolve(), style = MaterialTheme.typography.labelLargeEmphasized)
                    unit.goals.forEach { goal ->
                        Row(horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm)) {
                            Icon(
                                painter = painterResource(HitzIcons.Check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(CHECK_SIZE).padding(top = HitzSpacing.xxs),
                            )
                            Text(goal.resolve(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** The next milestone: what is left to reach it and the units of its section done so far. */
@Composable
private fun NextStage(milestone: Milestone, score: Int) {
    val section = milestone.section ?: return
    val left = milestone.points - score
    val done = section.units.count { it.isDone }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.raisedSurface,
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(HitzSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.feature_profile_score_next_milestone).uppercase(),
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
            StageText(section)
            LinearProgressIndicator(
                progress = { milestone.progress },
                modifier = Modifier.fillMaxWidth().padding(top = HitzSpacing.xs),
            )
            Text(
                text = pluralStringResource(
                    R.plurals.feature_profile_score_stage_left,
                    left,
                    left,
                    done,
                    section.units.size,
                ),
                style = MaterialTheme.typography.labelLargeEmphasized,
            )
            UnitPills(section)
        }
    }
}

/** The units of the next milestone's section, the ones done in the primary container. */
@Composable
private fun UnitPills(section: MilestoneSection) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
        verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
    ) {
        section.units.forEach { unit ->
            val unitState = if (unit.isDone) {
                R.string.feature_profile_score_unit_done
            } else {
                R.string.feature_profile_score_unit_left
            }
            val state = stringResource(unitState)
            Surface(
                shape = CircleShape,
                color = if (unit.isDone) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (unit.isDone) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.semantics { stateDescription = state },
            ) {
                Text(
                    text = unit.title.resolve(),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    modifier = Modifier.padding(
                        horizontal = HitzSpacing.md - HitzSpacing.xxs,
                        vertical = PILL_VERTICAL,
                    ),
                )
            }
        }
    }
}

/** A milestone ahead: its name and what it will mean, locked; one still to be published says so. */
@Composable
private fun LockedStage(milestone: Milestone) {
    val section = milestone.section
    val variant = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .padding(top = HitzSpacing.sm)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
        ) {
            Text(
                text = section?.title?.resolve() ?: stringResource(R.string.feature_profile_score_soon),
                style = MaterialTheme.typography.titleMedium,
                color = variant,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                painter = painterResource(HitzIcons.Lock),
                contentDescription = stringResource(R.string.feature_profile_score_locked),
                tint = variant,
                modifier = Modifier.size(LOCK_SIZE),
            )
        }
        Text(
            text = section?.description?.resolve() ?: stringResource(R.string.feature_profile_score_soon_body),
            style = MaterialTheme.typography.bodyMedium,
            color = variant,
        )
    }
}
