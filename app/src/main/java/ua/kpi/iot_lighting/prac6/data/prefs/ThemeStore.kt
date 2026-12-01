package ua.kpi.iot_lighting.prac6.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode

/**
 * Збереження вибраної теми (ПЗ26).
 *
 * Читається один раз у конструкторі, далі тримається у StateFlow,
 * тому перемикання одразу доходить до Compose без ручного перезапуску.
 */
class ThemeStore(
    private val prefs: SharedPreferences,
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    private val _mode = MutableStateFlow(ThemeMode.fromStorage(prefs.getString(KEY_MODE, null)))
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _mode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "iot_lighting_prac6_theme"
        private const val KEY_MODE = "theme_mode"
    }
}
