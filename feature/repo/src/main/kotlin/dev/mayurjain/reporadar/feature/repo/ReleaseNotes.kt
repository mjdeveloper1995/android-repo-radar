package dev.mayurjain.reporadar.feature.repo

/** Release notes are Markdown; for a preview we only want the first few readable lines. */
internal object ReleaseNotes {
    private val link = Regex("""\[([^\]]+)]\([^)]+\)""")
    private val decoration = Regex("""[*_`]+""")
    private val listMarker = Regex("""^([-*+]|\d+\.)\s+""")

    fun preview(body: String?, maxLines: Int = 4): String? = body.orEmpty()
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("<!--") && !it.startsWith("---") && !it.startsWith("|") }
        .map { line ->
            val isBullet = listMarker.containsMatchIn(line)
            val text = line.trimStart('#', ' ')
                .replace(listMarker, "")
                .replace(link, "$1")
                .replace(decoration, "")
                .trim()
            if (isBullet) "• $text" else text
        }
        .filter { it.isNotBlank() && it != "•" }
        .take(maxLines)
        .joinToString("\n")
        .ifBlank { null }
}
