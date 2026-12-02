@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.feature.profile.goal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eus.hitz.core.designsystem.component.HitzDailyGoalRing
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.motion.HitzReveal
import eus.hitz.core.designsystem.preview.HitzPreviews
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTextStyles
import eus.hitz.core.designsystem.theme.HitzTheme
import eus.hitz.core.domain.gamification.DailyGoalRules
import eus.hitz.core.domain.gamification.ObservePlayerUseCase
import eus.hitz.core.domain.gamification.PlayerSummary
import eus.hitz.core.domain.gamification.WeekDay
import eus.hitz.core.domain.settings.SettingsRepository
import eus.hitz.feature.profile.ProfilePreviewData
import eus.hitz.feature.profile.R
import eus.hitz.feature.profile.score.DetailSectionTitle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

private const val STOP_TIMEOUT_MILLIS = 5_000L
private const val PERCENT = 100
private const val LARGE_FONT_SCALE = 1.5f
private const val TRACK_ALPHA = 0.16f
private val CONTENT_MAX_WIDTH = 640.dp
private val HERO_PADDING = 20.dp
private val HERO_RING = 72.dp
private val DAY_RING = 34.dp
private val TILE_OUTER = 24.dp
private val TILE_INNER = 8.dp
private val TILE_GAP = 3.dp

/** Today, the week and the goal, as [DailyGoalScreen] shows them. */
data class DailyGoalUiState(
    val player: PlayerSummary,
    val goalMinutes: Int,
    val reminderEnabled: Boolean,
)

@HiltViewModel
class DailyGoalViewModel @Inject constructor(
    observePlayer: ObservePlayerUseCase,
    private val settings: SettingsRepository,
) : ViewModel() {
    /** Null while loading. */
    val state: StateFlow<DailyGoalUiState?> = combine(observePlayer(), settings.settings) { player, preferences ->
        DailyGoalUiState(player, preferences.dailyGoalMinutes, preferences.reminderEnabled)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setDailyGoal(minutes: Int) {
        viewModelScope.launch { settings.setDailyGoalMinutes(minutes) }
    }
}

@Composable
fun DailyGoalScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DailyGoalViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DailyGoalContent(state, onBack, viewModel::setDailyGoal, onOpenSettings)
}

/**
 * The daily goal in detail: today in the header, with the week; how steady the learner has been;
 * the minutes a day, to change them; and the reminder, set in the settings. Its header is built
 * like the score's, so both details read as one family.
 */
@Composable
internal fun DailyGoalContent(
    state: DailyGoalUiState?,
    onBack: () -> Unit,
    onGoalChange: (minutes: Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_profile_goal_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(HitzIcons.Back), stringResource(R.string.feature_profile_back))
                    }
                },
            )
        },
    ) { padding ->
        if (state == null) {
            Box(Modifier.padding(padding).fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            return@Scaffold
        }
        val large = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        Box(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .padding(horizontal = HitzSpacing.lg)
                    .padding(top = HitzSpacing.sm, bottom = HitzSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(HitzSpacing.xl),
            ) {
                HitzReveal(order = 0) { TodayHero(state.player) }
                HitzReveal(order = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.md)) {
                        DetailSectionTitle(
                            title = stringResource(R.string.feature_profile_goal_steady),
                            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
                        )
                        Steadiness(state.player, stacked = large)
                    }
                }
                HitzReveal(order = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.md)) {
                        DetailSectionTitle(
                            title = stringResource(R.string.feature_profile_goal_choose),
                            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
                        )
                        GoalChoice(state.goalMinutes, onGoalChange, inTwoRows = large)
                    }
                }
                HitzReveal(order = 3) { ReminderRow(state.reminderEnabled, onOpenSettings) }
            }
        }
    }
}

/** Today: the minutes done out of the goal, the ring, what is left and the days of this week. */
@Composable
private fun TodayHero(player: PlayerSummary) {
    val today = player.today
    val spoken = stringResource(R.string.feature_profile_today, today.minutesDone, today.goalMinutes)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(HERO_PADDING),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md)) {
                Text(
                    text = today.minutesDone.toString(),
                    style = HitzTextStyles.heroNumeral,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                )
                Column(Modifier.weight(1f).padding(bottom = HitzSpacing.sm).clearAndSetSemantics {}) {
                    Text(
                        text = stringResource(R.string.feature_profile_goal_of, today.goalMinutes),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = stringResource(R.string.feature_profile_goal_today),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HitzDailyGoalRing(
                    progress = today.progress,
                    size = HERO_RING,
                    trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = TRACK_ALPHA),
                    modifier = Modifier.align(Alignment.Top),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs)) {
                Text(
                    text = if (today.goalMet) {
                        stringResource(R.string.feature_profile_goal_met)
                    } else {
                        pluralStringResource(R.plurals.feature_profile_goal_left, today.minutesLeft, today.minutesLeft)
                    },
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(stringResource(R.string.feature_profile_goal_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HitzSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                player.week.forEach { WeekDayItem(it) }
            }
        }
    }
}

@Composable
private fun WeekDayItem(day: WeekDay) {
    // Day names in the app's language (Basque or Spanish), not the device's.
    val locale = Locale.forLanguageTag(if (LocalConfiguration.current.locales[0].language == "eu") "eu" else "es")
    val dayOfWeek = LocalDate.ofEpochDay(day.epochDay).dayOfWeek
    val percent = (day.progress * PERCENT).toInt()
    val description = stringResource(
        R.string.feature_profile_week_day,
        dayOfWeek.getDisplayName(TextStyle.FULL, locale),
        percent,
    )
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs),
    ) {
        HitzDailyGoalRing(
            progress = if (day.isFuture) 0f else day.progress,
            size = DAY_RING,
            trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = TRACK_ALPHA),
        )
        Text(
            text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
            style = with(MaterialTheme.typography) { if (day.isToday) labelLargeEmphasized else labelLarge },
        )
    }
}

/** Days with the goal met and minutes of study: two tiles side by side, or stacked with large fonts. */
@Composable
private fun Steadiness(player: PlayerSummary, stacked: Boolean) {
    val tiles = listOf(
        player.goalDays to stringResource(R.string.feature_profile_goal_days),
        player.totalMinutes to stringResource(R.string.feature_profile_study_minutes),
    )
    val shapes = if (stacked) {
        listOf(
            RoundedCornerShape(TILE_OUTER, TILE_OUTER, TILE_INNER, TILE_INNER),
            RoundedCornerShape(TILE_INNER, TILE_INNER, TILE_OUTER, TILE_OUTER),
        )
    } else {
        listOf(
            RoundedCornerShape(TILE_OUTER, TILE_INNER, TILE_INNER, TILE_OUTER),
            RoundedCornerShape(TILE_INNER, TILE_OUTER, TILE_OUTER, TILE_INNER),
        )
    }
    val tile = @Composable { index: Int, modifier: Modifier ->
        val (value, label) = tiles[index]
        Surface(
            modifier = modifier.semantics(mergeDescendants = true) {},
            shape = shapes[index],
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.padding(HitzSpacing.lg), verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs)) {
                Text(value.toString(), style = MaterialTheme.typography.headlineMediumEmphasized)
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            tile(0, Modifier.fillMaxWidth())
            tile(1, Modifier.fillMaxWidth())
        }
    } else {
        // Both tiles as tall as the taller one, whatever the label.
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            tile(0, Modifier.weight(1f).fillMaxHeight())
            tile(1, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/**
 * How many minutes a day count as the goal: a connected button group, or two rows of two with
 * large fonts so "10 min" is never cut.
 */
@Composable
private fun GoalChoice(selected: Int, onGoalChange: (Int) -> Unit, inTwoRows: Boolean) {
    val options = DailyGoalRules.GOAL_OPTIONS
    val rows = if (inTwoRows) options.chunked(2) else listOf(options)
    Column(verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                row.forEachIndexed { index, minutes ->
                    val checked = minutes == selected
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = { onGoalChange(minutes) },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            row.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                role = Role.RadioButton
                                this.selected = checked
                            },
                    ) {
                        Text(stringResource(R.string.feature_profile_goal_option, minutes), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The reminder, which lives in the settings: its state here, and a way there. */
@Composable
private fun ReminderRow(enabled: Boolean, onOpenSettings: () -> Unit) {
    val state = stringResource(if (enabled) R.string.feature_profile_on else R.string.feature_profile_off)
    ListItem(
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onOpenSettings),
        leadingContent = { Icon(painterResource(HitzIcons.Notifications), contentDescription = null) },
        headlineContent = { Text(stringResource(R.string.feature_profile_reminder)) },
        supportingContent = { Text(state + " · " + stringResource(R.string.feature_profile_reminder_description)) },
        trailingContent = { Icon(painterResource(HitzIcons.ChevronRight), contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

@HitzPreviews
@Composable
private fun DailyGoalPreview() {
    HitzTheme {
        DailyGoalContent(
            state = DailyGoalUiState(ProfilePreviewData.ready.player, goalMinutes = 10, reminderEnabled = true),
            onBack = {},
            onGoalChange = {},
            onOpenSettings = {},
        )
    }
}
