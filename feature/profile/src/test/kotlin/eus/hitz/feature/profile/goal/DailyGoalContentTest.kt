package eus.hitz.feature.profile.goal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
import eus.hitz.feature.profile.ProfilePreviewData
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class DailyGoalContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var closed = false
    private var goal: Int? = null
    private var settingsOpened = false

    private fun show(darkTheme: Boolean = false) {
        composeRule.setContent {
            HitzTheme(darkTheme = darkTheme) {
                DailyGoalContent(
                    state = DailyGoalUiState(ProfilePreviewData.ready.player, goalMinutes = 10, reminderEnabled = true),
                    onBack = { closed = true },
                    onGoalChange = { goal = it },
                    onOpenSettings = { settingsOpened = true },
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))
    }

    @Test
    fun showsTodayAndTheWeek() {
        show()
        composeRule.onNodeWithContentDescription("Hoy: 6 de 10 minutos").assertIsDisplayed()
        composeRule.onNodeWithText("Te faltan 4 minutos.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("lunes: 120 %").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("miércoles: 60 %").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        assertThat(closed).isTrue()
    }

    @Test
    fun theDailyGoalCanBeChanged() {
        show()
        scrollTo("15 min")
        composeRule.onNodeWithText("10 min").assertIsSelected()
        composeRule.onNodeWithText("15 min").performClick()
        assertThat(goal).isEqualTo(15)
    }

    @Test
    fun theReminderLeadsToTheSettings() {
        show()
        scrollTo("Recordatorio diario")
        composeRule.onNodeWithText("Recordatorio diario").performClick()
        assertThat(settingsOpened).isTrue()
    }

    @Test
    fun screenshot() {
        show()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/daily_goal.png")
    }

    @Test
    fun screenshotDark() {
        show(darkTheme = true)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/daily_goal_dark.png")
    }

    @Test
    fun screenshotFontScale200() {
        RuntimeEnvironment.setFontScale(2f)
        show()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/daily_goal_font_200.png")
    }
}
