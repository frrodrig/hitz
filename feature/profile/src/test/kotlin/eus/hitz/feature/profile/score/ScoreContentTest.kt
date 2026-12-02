package eus.hitz.feature.profile.score

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import eus.hitz.core.designsystem.theme.HitzTheme
import eus.hitz.core.domain.score.Score
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScoreContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var closed = false

    private fun show(score: Score?, darkTheme: Boolean = false, historyOpen: Boolean = false) = composeRule.setContent {
        HitzTheme(darkTheme = darkTheme) { ScoreContent(score, onBack = { closed = true }, historyOpen = historyOpen) }
    }

    @Test
    fun showsTheScoreAndTheNextMilestone() {
        show(ScorePreviewData.score)
        composeRule.onNodeWithContentDescription("Puntuación: 12 de 44, nivel A1").assertIsDisplayed()
        composeRule.onNodeWithText("Te faltan 2 puntos. Ya has terminado 4 de sus 6 unidades.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        assertThat(closed).isTrue()
    }

    @Test
    fun aReachedMilestoneShowsWhatItsUnitsTaught() {
        show(ScorePreviewData.score)
        // The last milestone reached starts open; a tap closes it.
        val goal = "Decir tu nombre y preguntar el de otra persona."
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(goal))
        composeRule.onNodeWithText(goal).assertIsDisplayed()
        composeRule.onNode(hasStateDescription("Desplegado")).performClick()
        composeRule.onNodeWithText(goal).assertDoesNotExist()
        composeRule.onNode(hasStateDescription("Plegado")).assertExists()
    }

    @Test
    fun theNextMilestoneSaysWhatIsLeftAndLaterOnesAreLocked() {
        show(ScorePreviewData.score)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Te faltan 2 puntos · 4 de 6 unidades"))
        composeRule.onNodeWithText("Estás aquí · 12 puntos").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Día a día"))
        composeRule.onAllNodesWithContentDescription("Bloqueado").assertCountEquals(6)
    }

    @Test
    fun theWeekOpensTheHistory() {
        show(ScorePreviewData.score)
        composeRule.onNodeWithText("+3 puntos esta semana").performClick()
        composeRule.onNodeWithText("Tu evolución").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Tu puntuación ha pasado de 0 a 12.").assertExists()
        composeRule.onNodeWithText("Hito «Primeros pasos»").assertIsDisplayed()
        composeRule.onNodeWithText("a 2 puntos").assertIsDisplayed()
    }

    @Test
    fun aNewLearnerSeesTheFirstMilestoneAhead() {
        show(ScorePreviewData.newLearner)
        composeRule.onNodeWithText("Ver tu evolución").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Te faltan 7 puntos · 0 de 2 unidades"))
        composeRule.onNodeWithText("Te faltan 7 puntos · 0 de 2 unidades").assertIsDisplayed()
    }

    @Test
    fun screenshot() {
        show(ScorePreviewData.score)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/score.png")
    }

    @Test
    fun screenshotDark() {
        show(ScorePreviewData.score, darkTheme = true)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/score_dark.png")
    }

    @Test
    fun screenshotFontScale200() {
        RuntimeEnvironment.setFontScale(2f)
        show(ScorePreviewData.score)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/score_font_200.png")
    }

    @Test
    fun screenshotNewLearner() {
        show(ScorePreviewData.newLearner)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/score_new_learner.png")
    }
}
