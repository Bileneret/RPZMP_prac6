package ua.kpi.iot_lighting.prac6.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ua.kpi.iot_lighting.prac6.domain.model.AlertCategory
import ua.kpi.iot_lighting.prac6.domain.model.AlertSettings

/**
 * Збереження перемикачів категорій сповіщень між запусками.
 *
 * SharedPreferences достатньо: налаштування маленькі й не потребують
 * транзакцій. Назви файлу унікальні для prac6, щоб не конфліктувати з КП3/КП4.
 */
class AlertSettingsStore(
    private val prefs: SharedPreferences,
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AlertSettings> = _settings.asStateFlow()

    fun setEnabled(category: AlertCategory, enabled: Boolean) {
        prefs.edit().putBoolean(key(category), enabled).apply()
        _settings.value = load()
    }

    private fun load(): AlertSettings {
        val map = AlertCategory.entries.associateWith { category ->
            prefs.getBoolean(key(category), true)
        }
        return AlertSettings(map)
    }

    private fun key(category: AlertCategory): String = "category_${category.name.lowercase()}"

    companion object {
        private const val PREFS_NAME = "iot_lighting_prac6_alerts"
    }
}
