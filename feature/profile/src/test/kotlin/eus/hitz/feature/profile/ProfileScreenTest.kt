package eus.hitz.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ProfileScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var scoreOpened = false
    private var dailyGoalOpened = false
    private var settingsOpened = false

    private fun show(darkTheme: Boolean = false) {
        composeRule.setContent {
            HitzTheme(darkTheme = darkTheme) {
                ProfileContent(
                    state = ProfilePreviewData.ready,
                    onOpenScore = { scoreOpened = true },
                    onOpenDailyGoal = { dailyGoalOpened = true },
                    onOpenSettings = { settingsOpened = true },
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    @Test
    fun theScoreTileOpensTheScore() {
        show()
        composeRule.onNodeWithText("Perfil").assertIsDisplayed()
        composeRule.onNodeWithText("1 de 4 hitos").assertIsDisplayed()
        composeRule.onNodeWithText("Puntuación").performClick()
        assertThat(scoreOpened).isTrue()
        assertThat(dailyGoalOpened).isFalse()
    }

    @Test
    fun theGoalTileShowsTodayAndOpensTheDailyGoal() {
        show()
        composeRule.onNodeWithText("Te faltan 4 min").assertIsDisplayed()
        composeRule.onNodeWithText("Objetivo de hoy").performClick()
        assertThat(dailyGoalOpened).isTrue()
        assertThat(scoreOpened).isFalse()
    }

    @Test
    fun achievementsShowTheirNextGoal() {
        show()
        scrollTo("Lecciones completadas")
        composeRule.onNodeWithText("Estudio").assertIsDisplayed()
        composeRule.onNodeWithText("Nivel 2 de 4 · 31 de 50").assertIsDisplayed()
    }

    @Test
    fun theGearOpensTheSettings() {
        show()
        composeRule.onNodeWithContentDescription("Ajustes").performClick()
        assertThat(settingsOpened).isTrue()
    }

    @Test
    fun screenshot() {
        show()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/profile.png")
    }

    @Test
    fun screenshotFontScale200() {
        RuntimeEnvironment.setFontScale(2f)
        show()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/profile_font_200.png")
    }
}
