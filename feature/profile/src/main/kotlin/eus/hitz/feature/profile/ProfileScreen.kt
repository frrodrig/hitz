@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.feature.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eus.hitz.core.designsystem.component.HitzDailyGoalRing
import eus.hitz.core.designsystem.component.HitzMascot
import eus.hitz.core.designsystem.component.HitzScoreBadge
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.preview.HitzPreviews
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTextStyles
import eus.hitz.core.designsystem.theme.HitzTheme
import eus.hitz.core.domain.gamification.AchievementProgress
import eus.hitz.core.domain.gamification.AchievementType
import eus.hitz.core.domain.gamification.DailyProgress
import eus.hitz.core.domain.gamification.PlayerSummary
import eus.hitz.core.domain.gamification.WeekDay
import eus.hitz.core.domain.score.Score
import eus.hitz.core.domain.settings.UserSettings
import eus.hitz.feature.profile.score.ScorePreviewData

private const val LARGE_FONT_SCALE = 1.5f
private val CONTENT_MAX_WIDTH = 640.dp
private val TILE_ICON = 24.dp
private val TILE_NUMBER = 48.sp
private val BADGE = 40.dp
private val BADGE_ICON = 22.dp
private val CHEVRON = 20.dp

@Composable
fun ProfileScreen(
    onOpenScore: () -> Unit,
    onOpenDailyGoal: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProfileContent(
        state = state,
        onOpenScore = onOpenScore,
        onOpenDailyGoal = onOpenDailyGoal,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

/**
 * The learner at a glance: the score and today's goal, each one a small version of its details'
 * header and a way into them, and the achievements, which live only here. The settings are behind
 * the gear in the header.
 */
@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    onOpenScore: () -> Unit,
    onOpenDailyGoal: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        when (state) {
            ProfileUiState.Loading -> Box(contentAlignment = Alignment.Center) { LoadingIndicator() }
            is ProfileUiState.Ready -> Box(contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH),
                    contentPadding = PaddingValues(vertical = HitzSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
                ) {
                    item(key = "header") { Header(onOpenSettings) }
                    item(key = "tiles") { SummaryTiles(state, onOpenScore, onOpenDailyGoal) }
                    sectionTitle(R.string.feature_profile_achievements)
                    item(key = "achievements") { Achievements(state) }
                }
            }
        }
    }
}

@Composable
private fun Header(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = HitzSpacing.xl, end = HitzSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HitzSpacing.lg),
    ) {
        HitzMascot(size = 80.dp, framed = true, contentDescription = null)
        Text(
            text = stringResource(R.string.feature_profile_title),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onOpenSettings) {
            Icon(
                painter = painterResource(HitzIcons.Settings),
                contentDescription = stringResource(R.string.feature_profile_settings),
            )
        }
    }
}

/** The score and today's goal side by side, or one over the other with large fonts. */
@Composable
private fun SummaryTiles(state: ProfileUiState.Ready, onOpenScore: () -> Unit, onOpenDailyGoal: () -> Unit) {
    val large = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val score = @Composable { modifier: Modifier -> ScoreTile(state.score, onOpenScore, modifier) }
    val goal = @Composable { modifier: Modifier -> GoalTile(state.player.today, onOpenDailyGoal, modifier) }
    val padding = Modifier.padding(horizontal = HitzSpacing.lg)
    if (large) {
        Column(padding, verticalArrangement = Arrangement.spacedBy(HitzSpacing.sm)) {
            score(Modifier.fillMaxWidth())
            goal(Modifier.fillMaxWidth())
        }
    } else {
        // Both tiles as tall as the taller one, whatever the text.
        Row(padding.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm)) {
            score(Modifier.weight(1f).fillMaxHeight())
            goal(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** The score's header in small: same colour, figure and badge; it opens the score's details. */
@Composable
private fun ScoreTile(score: Score, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val reached = score.milestones.count { it.isReached }
    Tile(
        label = stringResource(R.string.feature_profile_score_tile),
        icon = { HitzScoreBadge(size = TILE_ICON) },
        figure = score.value.toString(),
        unit = stringResource(R.string.feature_profile_score_tile_scale, score.max, score.level),
        status = pluralStringResource(
            R.plurals.feature_profile_score_milestones,
            score.milestones.size,
            reached,
            score.milestones.size,
        ),
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
        onClick = onClick,
        modifier = modifier,
    )
}

/** Today's goal in small: the ring, the minutes and what is left; it opens the goal's details. */
@Composable
private fun GoalTile(today: DailyProgress, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Tile(
        label = stringResource(R.string.feature_profile_goal_tile),
        icon = {
            HitzDailyGoalRing(
                progress = today.progress,
                size = TILE_ICON,
                trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = RING_TRACK_ALPHA),
            )
        },
        figure = today.minutesDone.toString(),
        unit = stringResource(R.string.feature_profile_goal_of, today.goalMinutes),
        status = if (today.goalMet) {
            stringResource(R.string.feature_profile_goal_tile_met)
        } else {
            pluralStringResource(R.plurals.feature_profile_goal_tile_left, today.minutesLeft, today.minutesLeft)
        },
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
        onClick = onClick,
        modifier = modifier,
    )
}

private const val RING_TRACK_ALPHA = 0.16f

@Composable
private fun Tile(
    label: String,
    icon: @Composable () -> Unit,
    figure: String,
    unit: String,
    status: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.padding(
                start = HitzSpacing.lg + HitzSpacing.xxs,
                end = HitzSpacing.lg,
                top = HitzSpacing.lg,
                bottom = HitzSpacing.lg + HitzSpacing.xxs,
            ),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HitzSpacing.sm),
            ) {
                icon()
                Text(label, style = MaterialTheme.typography.labelLargeEmphasized, modifier = Modifier.weight(1f))
                Icon(
                    painter = painterResource(HitzIcons.ChevronRight),
                    contentDescription = null,
                    modifier = Modifier.size(CHEVRON),
                )
            }
            Row(
                modifier = Modifier.padding(top = HitzSpacing.xs + HitzSpacing.xxs),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(HitzSpacing.xs + HitzSpacing.xxs),
            ) {
                Text(figure, style = TileNumber)
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodyMediumEmphasized,
                    modifier = Modifier.padding(bottom = HitzSpacing.xs),
                )
            }
            Text(status, style = MaterialTheme.typography.titleSmallEmphasized)
        }
    }
}

private val TileNumber: TextStyle
    get() = HitzTextStyles.heroNumeral.copy(fontSize = TILE_NUMBER, lineHeight = TILE_NUMBER)

/** The stars of the challenges and every achievement, as one group of rows with their badges. */
@Composable
private fun Achievements(state: ProfileUiState.Ready) {
    val achievements = state.player.achievements
    Group(listOf<AchievementProgress?>(null) + achievements) { achievement, shape ->
        if (achievement == null) {
            StarsRow(state.stars, state.maxStars, shape)
        } else {
            AchievementRow(achievement, shape)
        }
    }
}

@Composable
private fun StarsRow(stars: Int, maxStars: Int, shape: Shape) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = HitzSpacing.lg, vertical = HitzSpacing.md + HitzSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md + HitzSpacing.xxs),
    ) {
        Badge(
            icon = HitzIcons.Star,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
            text = stringResource(R.string.feature_profile_stars),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.feature_profile_stars_value, stars, maxStars),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }
}

@Composable
private fun AchievementRow(progress: AchievementProgress, shape: Shape) {
    val name = stringResource(
        when (progress.type) {
            AchievementType.GoalDays -> R.string.feature_profile_achievement_goal_days
            AchievementType.StudyMinutes -> R.string.feature_profile_achievement_study_minutes
            AchievementType.Lessons -> R.string.feature_profile_achievement_lessons
            AchievementType.Perfect -> R.string.feature_profile_achievement_perfect
            AchievementType.Stories -> R.string.feature_profile_achievement_stories
            AchievementType.ThreeStars -> R.string.feature_profile_achievement_three_stars
        },
    )
    // "Constancia: días con el objetivo cumplido": the name, then what it counts.
    val title = name.substringBefore(": ")
    val counts = name.substringAfter(": ", missingDelimiterValue = "").replaceFirstChar { it.uppercase() }
    val next = progress.nextTarget
    val tiers = progress.type.thresholds.size
    val supporting = if (next == null) {
        stringResource(R.string.feature_profile_achievement_complete, tiers)
    } else {
        stringResource(R.string.feature_profile_achievement_next, progress.tier, tiers, progress.value, next)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = HitzSpacing.lg, vertical = HitzSpacing.md + HitzSpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md + HitzSpacing.xxs),
    ) {
        Badge(
            icon = progress.type.icon,
            container = MaterialTheme.colorScheme.tertiary,
            content = MaterialTheme.colorScheme.onTertiary,
            cookie = true,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs)) {
            Text(title, style = MaterialTheme.typography.titleSmallEmphasized)
            if (counts.isNotEmpty()) {
                Text(
                    text = counts,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { if (next == null) 1f else (progress.value.toFloat() / next).coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth().padding(vertical = HitzSpacing.xs + HitzSpacing.xxs),
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** An achievement's badge: a cookie for the achievements, a circle for the stars. */
@Composable
private fun Badge(@DrawableRes icon: Int, container: Color, content: Color, cookie: Boolean = false, size: Dp = BADGE) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(if (cookie) MaterialShapes.Cookie9Sided.toShape() else MaterialShapes.Circle.toShape())
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(BADGE_ICON))
    }
}

private val AchievementType.icon: Int
    get() = when (this) {
        AchievementType.GoalDays -> HitzIcons.CalendarCheck
        AchievementType.StudyMinutes -> HitzIcons.Clock
        AchievementType.Lessons -> HitzIcons.Book
        AchievementType.Perfect -> HitzIcons.Verified
        AchievementType.Stories -> HitzIcons.Stories
        AchievementType.ThreeStars -> HitzIcons.Star
    }

@HitzPreviews
@Composable
private fun ProfileContentPreview() {
    HitzTheme {
        ProfileContent(
            state = ProfilePreviewData.ready,
            onOpenScore = {},
            onOpenDailyGoal = {},
            onOpenSettings = {},
        )
    }
}

internal object ProfilePreviewData {
    /** Wednesday 2026-11-04. */
    private const val TODAY = 20_761L
    private const val MONDAY = TODAY - 2

    val ready = ProfileUiState.Ready(
        player = PlayerSummary(
            today = DailyProgress(activeMillis = 6 * 60_000L, goalMinutes = 10),
            week = listOf(1.2f, 0.4f, 0.6f, 0f, 0f, 0f, 0f).mapIndexed { index, progress ->
                val day = MONDAY + index
                WeekDay(day, progress, isToday = day == TODAY, isFuture = day > TODAY)
            },
            goalDays = 12,
            totalMinutes = 184,
            achievements = listOf(
                AchievementProgress(AchievementType.GoalDays, 12),
                AchievementProgress(AchievementType.StudyMinutes, 184),
                AchievementProgress(AchievementType.Lessons, 31),
                AchievementProgress(AchievementType.Perfect, 12),
                AchievementProgress(AchievementType.Stories, 3),
                AchievementProgress(AchievementType.ThreeStars, 2),
            ),
        ),
        settings = UserSettings(speakingEnabled = true, reminderEnabled = false, dailyGoalMinutes = 10),
        score = ScorePreviewData.score,
        stars = 11,
        maxStars = 72,
    )
}
