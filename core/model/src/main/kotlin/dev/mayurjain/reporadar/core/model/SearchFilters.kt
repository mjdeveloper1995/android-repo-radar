package dev.mayurjain.reporadar.core.model

enum class SortOrder(val apiValue: String?) {
    BEST_MATCH(null),
    STARS("stars"),
    RECENTLY_UPDATED("updated"),
}

/** Languages offered as quick filters. `null` means any language. */
enum class LanguageFilter(val apiName: String?) {
    ANY(null),
    KOTLIN("kotlin"),
    JAVA("java"),
    DART("dart"),
    SWIFT("swift"),
    TYPESCRIPT("typescript"),
}

data class SearchFilters(
    val query: String = "",
    val sort: SortOrder = SortOrder.STARS,
    val language: LanguageFilter = LanguageFilter.ANY,
)
