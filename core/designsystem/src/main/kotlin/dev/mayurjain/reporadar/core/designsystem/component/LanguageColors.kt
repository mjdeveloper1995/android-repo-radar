package dev.mayurjain.reporadar.core.designsystem.component

import androidx.compose.ui.graphics.Color

/** The colours GitHub uses for the most common languages (from github-linguist). */
object LanguageColors {
    private val colors = mapOf(
        "kotlin" to 0xFFA97BFF,
        "java" to 0xFFB07219,
        "dart" to 0xFF00B4AB,
        "swift" to 0xFFF05138,
        "typescript" to 0xFF3178C6,
        "javascript" to 0xFFF1E05A,
        "python" to 0xFF3572A5,
        "go" to 0xFF00ADD8,
        "rust" to 0xFFDEA584,
        "c++" to 0xFFF34B7D,
        "c" to 0xFF555555,
        "c#" to 0xFF178600,
        "objective-c" to 0xFF438EFF,
        "ruby" to 0xFF701516,
        "html" to 0xFFE34C26,
        "shell" to 0xFF89E051,
        "vue" to 0xFF41B883,
    )

    fun of(language: String): Color = Color(colors[language.lowercase()] ?: 0xFF8B8B9E)
}
