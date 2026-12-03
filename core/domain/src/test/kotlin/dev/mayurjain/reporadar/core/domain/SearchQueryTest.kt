package dev.mayurjain.reporadar.core.domain

import dev.mayurjain.reporadar.core.domain.search.SearchQuery
import dev.mayurjain.reporadar.core.model.LanguageFilter
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SearchQueryTest {
    @Test fun `empty box discovers popular repos`() {
        assertEquals(SearchQuery.DISCOVER, SearchQuery.build(SearchFilters()))
    }

    @Test fun `whitespace is tidied`() {
        assertEquals("jetpack compose", SearchQuery.build(SearchFilters("  jetpack   compose ")))
    }

    @Test fun `language filter is appended`() {
        assertEquals("paging language:kotlin", SearchQuery.build(SearchFilters("paging", language = LanguageFilter.KOTLIN)))
        assertEquals("stars:>5000 language:dart", SearchQuery.build(SearchFilters(language = LanguageFilter.DART)))
    }

    @Test fun `a typed language qualifier wins over the chip`() {
        assertEquals("http language:go", SearchQuery.build(SearchFilters("http language:go", language = LanguageFilter.KOTLIN)))
    }

    @Test fun `cache key ignores case and spacing but not sort`() {
        val a = SearchQuery.cacheKey(SearchFilters("Compose  UI"))
        val b = SearchQuery.cacheKey(SearchFilters("compose ui"))
        assertEquals(a, b)
        assertNotEquals(a, SearchQuery.cacheKey(SearchFilters("compose ui", sort = SortOrder.RECENTLY_UPDATED)))
    }
}
