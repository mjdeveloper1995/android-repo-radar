package dev.mayurjain.reporadar.core.domain.search

import dev.mayurjain.reporadar.core.model.SearchFilters

/** Turns what the user typed and picked into a GitHub search `q` string. */
object SearchQuery {
    /** With an empty box we still show something useful: popular repos. */
    const val DISCOVER = "stars:>5000"

    fun build(filters: SearchFilters): String {
        val text = filters.query.trim().replace(Regex("\\s+"), " ")
        val base = text.ifEmpty { DISCOVER }
        val language = filters.language.apiName
        return if (language == null || base.contains("language:", ignoreCase = true)) base else "$base language:$language"
    }

    /** Cached pages are stored per query + sort, so switching back is instant and works offline. */
    fun cacheKey(filters: SearchFilters): String = "${build(filters).lowercase()}|${filters.sort.name}"
}
