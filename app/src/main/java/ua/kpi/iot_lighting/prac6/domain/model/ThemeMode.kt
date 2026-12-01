package ua.kpi.iot_lighting.prac6.domain.model

/**
 * Вибір теми оформлення (ПЗ26).
 *
 * SYSTEM повторює налаштування Android, LIGHT і DARK фіксують схему
 * незалежно від системи. Вибір зберігається між запусками.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        /** Повертає збережене значення або SYSTEM, якщо запис пошкоджений. */
        fun fromStorage(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}
