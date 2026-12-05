package io.github.telegravity.app.locale

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.telegravity.app.HiltTestActivity
import io.github.telegravity.app.R
import io.github.telegravity.core.model.AppLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The in-app language must change rendered strings without recreating the activity. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GravityLocaleTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Test
    fun switchingFromAndToSystemLanguagePreservesRememberedScreenState() {
        val language = mutableStateOf(AppLanguage.SYSTEM)
        val route = mutableStateOf("Appearance")
        composeRule.setContent {
            GravityLocale(language.value) {
                val rememberedRoute = remember { route.value }
                Text(rememberedRoute)
            }
        }

        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.runOnIdle {
            route.value = "Home"
            language.value = AppLanguage.RUSSIAN
        }
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()

        composeRule.runOnIdle { language.value = AppLanguage.SYSTEM }
        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
    }

    @Test
    fun switchingTheLanguageReRendersTheStrings() {
        val language = mutableStateOf(AppLanguage.ENGLISH)
        composeRule.setContent {
            GravityLocale(language.value) {
                Text(text = stringResource(R.string.destination_settings))
            }
        }

        composeRule.onNodeWithText("Settings").assertIsDisplayed()

        composeRule.runOnIdle { language.value = AppLanguage.RUSSIAN }

        composeRule.onNodeWithText("Настройки").assertIsDisplayed()
    }
}
