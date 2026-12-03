package dev.mayurjain.reporadar.core.model

enum class ThemePreference { SYSTEM, LIGHT, DARK }

/** How often the background job checks followed repos for new releases. */
enum class CheckInterval(val hours: Long?) {
    OFF(null),
    EVERY_6_HOURS(6),
    EVERY_12_HOURS(12),
    DAILY(24),
}

data class UserPreferences(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val checkInterval: CheckInterval = CheckInterval.EVERY_6_HOURS,
    val notifyOnRelease: Boolean = true,
    val wifiOnly: Boolean = false,
)
