package ua.kpi.iot_lighting.prac6.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode
import ua.kpi.iot_lighting.prac6.ui.screens.system.SystemScreen
import ua.kpi.iot_lighting.prac6.ui.theme.IoTLightingTheme

@RunWith(AndroidJUnit4::class)
class SystemScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun systemScreenShowsThemeAndResources() {
        val container = AppContainer(ApplicationProvider.getApplicationContext())

        compose.setContent {
            IoTLightingTheme(mode = ThemeMode.LIGHT) {
                SystemScreen(container)
            }
        }

        compose.onNodeWithText("Тема оформлення").assertIsDisplayed()
        compose.onNodeWithText("Системна").assertIsDisplayed()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("CPU застосунку").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("CPU застосунку").assertIsDisplayed()
        compose.onNodeWithText("Батарея").assertIsDisplayed()
    }
}
