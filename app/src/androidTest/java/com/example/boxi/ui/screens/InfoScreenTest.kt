package com.example.boxi.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.boxi.ui.theme.BoxiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test pre [InfoScreen] - bezi na emulatori alebo na realnom zariadeni.
 *
 * Demonstruje pouzitie Compose Testing API. Pre rozsirenie sa to da rozsirovat na
 * dalsie obrazovky, ale tie potrebuju viac priprav (mock ViewModel-u, fake
 * NavController atd.). InfoScreen je staticka, takze sa hodi na ukazku.
 *
 * Spustenie: `./gradlew connectedAndroidTest`
 *
 * @author Jana Kovárová
 */
@RunWith(AndroidJUnit4::class)
class InfoScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun zobrazi_nazov_appky() {
        composeRule.setContent {
            BoxiTheme { InfoScreen() }
        }

        composeRule.onNodeWithText("Boxi").assertIsDisplayed()
    }

    @Test
    fun zobrazi_sekciu_O_appke() {
        composeRule.setContent {
            BoxiTheme { InfoScreen() }
        }

        composeRule.onNodeWithText("O appke").assertIsDisplayed()
    }

    @Test
    fun zobrazi_sekciu_navodu() {
        composeRule.setContent {
            BoxiTheme { InfoScreen() }
        }

        composeRule.onNodeWithText("Ako sa používa").assertIsDisplayed()
    }
}
