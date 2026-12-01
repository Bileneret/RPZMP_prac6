package ua.kpi.iot_lighting.prac6.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode
import ua.kpi.iot_lighting.prac6.ui.screens.files.FilesScreen
import ua.kpi.iot_lighting.prac6.ui.theme.IoTLightingTheme

@RunWith(AndroidJUnit4::class)
class FilesScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun filesScreenShowsExportAndImportControls() {
        val container = AppContainer(ApplicationProvider.getApplicationContext())

        compose.setContent {
            IoTLightingTheme(mode = ThemeMode.LIGHT) {
                FilesScreen(container = container, onBack = {})
            }
        }

        compose.onNodeWithText("Період експорту").assertIsDisplayed()
        compose.onNodeWithText("CSV").assertIsDisplayed()
        compose.onNodeWithText("JSON").assertIsDisplayed()
        compose.onNodeWithText("Імпорт").assertIsDisplayed()
    }
}
