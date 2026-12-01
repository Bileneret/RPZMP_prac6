package ua.kpi.iot_lighting.prac6.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Test
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode
import ua.kpi.iot_lighting.prac6.testing.FakeSharedPreferences

class ThemeStoreTest {

    @Test
    fun `defaults to system theme when nothing saved`() {
        val store = ThemeStore(FakeSharedPreferences())

        assertEquals(ThemeMode.SYSTEM, store.mode.value)
    }

    @Test
    fun `saved choice is exposed through state flow`() {
        val store = ThemeStore(FakeSharedPreferences())

        store.setMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, store.mode.value)
    }

    @Test
    fun `choice survives a new store instance`() {
        val prefs = FakeSharedPreferences()
        ThemeStore(prefs).setMode(ThemeMode.DARK)

        val recreated = ThemeStore(prefs)

        assertEquals(ThemeMode.DARK, recreated.mode.value)
    }

    @Test
    fun `each mode is stored by name`() {
        val prefs = FakeSharedPreferences()
        val store = ThemeStore(prefs)

        ThemeMode.entries.forEach { mode ->
            store.setMode(mode)
            assertEquals(mode.name, prefs.values["theme_mode"])
        }
    }

    @Test
    fun `unknown stored value falls back to system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("SEPIA"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("LIGHT"))
    }
}
