@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package eus.hitz.feature.profile.score

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eus.hitz.core.designsystem.icon.HitzIcons
import eus.hitz.core.designsystem.motion.HitzReveal
import eus.hitz.core.designsystem.preview.HitzPreviews
import eus.hitz.core.designsystem.theme.HitzSpacing
import eus.hitz.core.designsystem.theme.HitzTheme
import eus.hitz.core.domain.score.Milestone
import eus.hitz.core.domain.score.MilestoneSection
import eus.hitz.core.domain.score.MilestoneUnit
import eus.hitz.core.domain.score.ObserveScoreUseCase
import eus.hitz.core.domain.score.Score
import eus.hitz.core.domain.score.ScorePoint
import eus.hitz.core.domain.score.ScoreRules
import eus.hitz.core.model.content.CefrLevel
import eus.hitz.core.model.content.LocalizedText
import eus.hitz.feature.profile.R
import eus.hitz.feature.profile.resolve
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val STOP_TIMEOUT_MILLIS = 5_000L

/** The details keep a readable width on wide windows. */
private val CONTENT_MAX_WIDTH = 640.dp
private val SHEET_DOT = 10.dp
private val SHEET_DOT_BORDER = 2.dp

@HiltViewModel
class ScoreViewModel @Inject constructor(observeScore: ObserveScoreUseCase) : ViewModel() {
    /** Null while loading. */
    val score: StateFlow<Score?> =
        observeScore().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)
}

@Composable
fun ScoreScreen(onBack: () -> Unit, viewModel: ScoreViewModel = hiltViewModel()) {
    val score by viewModel.score.collectAsStateWithLifecycle()
    ScoreContent(score, onBack)
}

/**
 * The score in detail: where the learner is, the milestones (one per section) with what each one
 * means, and how the score is worked out. Its history opens in a bottom sheet from the header.
 */
@Composable
internal fun ScoreContent(
    score: Score?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    historyOpen: Boolean = false,
) {
    var showHistory by rememberSaveable { mutableStateOf(historyOpen) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_profile_score_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(HitzIcons.Back), stringResource(R.string.feature_profile_back))
                    }
                },
            )
        },
    ) { padding ->
        if (score == null) {
            Box(Modifier.padding(padding).fillMaxSize(), Alignment.Center) { LoadingIndicator() }
        } else {
            // The last milestone reached starts open, to show what it means.
            var expanded by rememberSaveable { mutableStateOf(score.milestones.lastOrNull { it.isReached }?.points) }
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
                    HitzReveal(order = 0) { ScoreHero(score, onOpenHistory = { showHistory = true }) }
                    HitzReveal(order = 1) { MilestonesHeading() }
                    HitzReveal(order = 2) {
                        MilestoneRail(
                            score = score,
                            expanded = expanded,
                            onToggle = { points -> expanded = if (expanded == points) null else points },
                        )
                    }
                    HitzReveal(order = 3) { HowItWorks(score.max) }
                }
            }
            if (showHistory) {
                ScoreHistorySheet(score, onDismiss = { showHistory = false })
            }
        }
    }
}

@Composable
private fun MilestonesHeading() {
    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xs)) {
        DetailSectionTitle(
            title = stringResource(R.string.feature_profile_score_can_do),
            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
        )
        Text(
            text = stringResource(R.string.feature_profile_score_can_do_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
        )
    }
}

@Composable
private fun HowItWorks(max: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.sm)) {
        DetailSectionTitle(
            title = stringResource(R.string.feature_profile_score_how),
            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
        )
        val how = if (max > ScoreRules.A1_TOP) {
            stringResource(R.string.feature_profile_score_how_body_a2, ScoreRules.A1_TOP, ScoreRules.A2_TOP, max)
        } else {
            stringResource(R.string.feature_profile_score_how_body, max)
        }
        Text(
            text = how,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = HitzSpacing.xs),
        )
    }
}

/**
 * The score's history, on demand: the points of the week, the chart with the milestones as guides,
 * the day the last milestone was reached and how far the next one is. Back closes it.
 */
@Composable
private fun ScoreHistorySheet(score: Score, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = HitzSpacing.xl, end = HitzSpacing.xl, bottom = HitzSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(HitzSpacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs)) {
                DetailSectionTitle(stringResource(R.string.feature_profile_score_history))
                val gained = score.gainedThisWeek
                val week = pluralStringResource(R.plurals.feature_profile_score_week, gained, gained)
                Text(
                    text = week + " · " + stringResource(R.string.feature_profile_score_total, score.value),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScoreChart(score)
            HistoryFacts(score)
        }
    }
}

/** The last milestone reached, with its day, and the next one with the points to it. */
@Composable
private fun HistoryFacts(score: Score) {
    val reached = score.milestones.lastOrNull { it.isReached }
    val next = score.nextMilestone
    if (reached == null && next == null) return
    Column(verticalArrangement = Arrangement.spacedBy(HitzSpacing.xxs)) {
        val rows = listOfNotNull(reached?.let { true to it }, next?.let { false to it })
        rows.forEachIndexed { index, (isReached, milestone) ->
            val name = milestone.section?.title?.resolve() ?: stringResource(R.string.feature_profile_score_soon)
            val shape = when {
                rows.size == 1 -> MaterialTheme.shapes.large
                index == 0 -> MaterialTheme.shapes.large.copy(
                    bottomStart = MaterialTheme.shapes.extraSmall.bottomStart,
                    bottomEnd = MaterialTheme.shapes.extraSmall.bottomEnd,
                )
                else -> MaterialTheme.shapes.large.copy(
                    topStart = MaterialTheme.shapes.extraSmall.topStart,
                    topEnd = MaterialTheme.shapes.extraSmall.topEnd,
                )
            }
            Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = HitzSpacing.lg, vertical = HitzSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HitzSpacing.md),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isReached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(SHEET_DOT_BORDER, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(SHEET_DOT),
                    ) {}
                    val label = if (isReached) {
                        R.string.feature_profile_score_reached
                    } else {
                        R.string.feature_profile_score_next
                    }
                    Text(
                        text = stringResource(label, name),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    val left = milestone.points - score.value
                    Text(
                        text = if (isReached) {
                            milestone.reachedOn?.let { formatDay(it) }.orEmpty()
                        } else {
                            pluralStringResource(R.plurals.feature_profile_score_points_away, left, left)
                        },
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

internal object ScorePreviewData {
    private const val TODAY = 20_761L
    private const val UNITS_DONE = 4
    private const val SECOND_SECTION_FIRST_UNIT = 4

    private fun text(es: String, eu: String) = LocalizedText(es, eu)

    private fun MilestoneSection.notDone() = copy(units = units.map { it.copy(isDone = false) })

    private val firstSection = MilestoneSection(
        id = "s1",
        title = text("Primeros pasos", "Lehen urratsak"),
        description = text(
            "Saludar, presentarse, ubicarse en el pueblo y hablar de la familia.",
            "Agurtu, aurkeztu, herrian kokatu eta familiaz hitz egin.",
        ),
        units = listOf(
            MilestoneUnit(
                "u01-1",
                text("¡Hola!", "Kaixo!"),
                listOf(
                    text("Saludar y despedirse según el momento del día.", "Eguneko unearen arabera agurtu."),
                    text("Decir tu nombre y preguntar el de otra persona.", "Zure izena esan eta bestearena galdetu."),
                ),
                isDone = true,
            ),
            MilestoneUnit(
                "u01-2",
                text("¿Quién eres?", "Nor zara?"),
                listOf(text("Presentarte y presentar a otras personas.", "Zure burua eta besteak aurkeztu.")),
                isDone = true,
            ),
        ),
    )

    private val secondSection = MilestoneSection(
        id = "s2",
        title = text("En casa y en la calle", "Etxean eta kalean"),
        description = text(
            "Describir la casa, hablar de comida y hacer compras.",
            "Etxea deskribatu, janariaz hitz egin eta erosketak egin.",
        ),
        units = listOf("La casa", "Buscando casa", "Comida favorita", "En la cocina", "En la tienda", "Un regalo")
            .mapIndexed { index, title ->
                val id = "u0${index / 2 + SECOND_SECTION_FIRST_UNIT}-${index % 2 + 1}"
                MilestoneUnit(id, text(title, title), emptyList(), isDone = index < UNITS_DONE)
            },
    )

    /** The sections after the second one, as in the course, without units (they are locked). */
    private val laterSections = listOf(
        "s3" to text("Día a día", "Egunez egun") to text(
            "Contar lo que has hecho y harás, hablar de la salud y cuidar el entorno.",
            "Egin duzuna eta egingo duzuna kontatu, osasunaz hitz egin eta ingurua zaindu.",
        ),
        "s4" to text("Mirando al mundo", "Munduari begira") to text(
            "Comparar lugares, hablar del trabajo y del tiempo libre.",
            "Lekuak alderatu, lanaz eta aisialdiaz hitz egin.",
        ),
        "s5" to text("Entre amigos", "Lagunartean") to text(
            "Hablar de tus costumbres y recuerdos, dar tu opinión y contar lo que ha pasado.",
            "Zure ohiturez eta oroitzapenez hitz egin, iritzia eman eta gertatutakoa kontatu.",
        ),
        "s6" to text("A nuestro alrededor", "Gure inguruan") to text(
            "Comparar personas, opinar sobre cambios, describir tu entorno, dar consejos y quejarte.",
            "Pertsonak alderatu, aldaketei buruz iritzia eman, ingurua deskribatu, aholkuak eman eta kexatu.",
        ),
    ).map { (head, description) -> MilestoneSection(head.first, head.second, description, emptyList()) }

    /** The course's milestones as the app computes them: four in A1, two published in A2, two to come. */
    private val courseMilestones = listOf(
        Milestone(CefrLevel.A1, 7, firstSection, progress = 1f, reachedOn = TODAY - 12),
        Milestone(CefrLevel.A1, 14, secondSection, progress = 0.68f, reachedOn = null),
        Milestone(CefrLevel.A1, 21, laterSections[0], progress = 0f, reachedOn = null),
        Milestone(CefrLevel.A1, 29, laterSections[1], progress = 0f, reachedOn = null),
        Milestone(CefrLevel.A2, 36, laterSections[2], progress = 0f, reachedOn = null),
        Milestone(CefrLevel.A2, 44, laterSections[3], progress = 0f, reachedOn = null),
        Milestone(CefrLevel.A2, 51, null, progress = 0f, reachedOn = null),
        Milestone(CefrLevel.A2, 59, null, progress = 0f, reachedOn = null),
    )

    val score = Score(
        value = 12,
        max = 44,
        level = CefrLevel.A1,
        progressToNext = 0.2f,
        gainedThisWeek = 3,
        history = listOf(
            ScorePoint(TODAY - 28, 0),
            ScorePoint(TODAY - 20, 3),
            ScorePoint(TODAY - 12, 7),
            ScorePoint(TODAY - 6, 9),
            ScorePoint(TODAY, 12),
        ),
        milestones = courseMilestones,
    )

    val newLearner = Score(
        value = 0,
        max = 44,
        level = CefrLevel.A1,
        progressToNext = 0f,
        gainedThisWeek = 0,
        history = listOf(ScorePoint(TODAY, 0)),
        milestones = courseMilestones.map { it.copy(section = it.section?.notDone(), progress = 0f, reachedOn = null) },
    )
}

@HitzPreviews
@Composable
private fun ScorePreview() {
    HitzTheme { ScoreContent(ScorePreviewData.score, onBack = {}) }
}

@HitzPreviews
@Composable
private fun ScoreHistoryPreview() {
    HitzTheme { ScoreContent(ScorePreviewData.score, onBack = {}, historyOpen = true) }
}
