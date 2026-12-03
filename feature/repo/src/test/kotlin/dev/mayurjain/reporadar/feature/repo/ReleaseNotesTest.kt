package dev.mayurjain.reporadar.feature.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseNotesTest {
    @Test fun `markdown is flattened into readable lines`() {
        val body = """
            <!-- auto-generated -->
            ## What's Changed
            * Fix **crash** on start by @dev in [#12](https://github.com/a/b/pull/12)
            - Update `okhttp` to 5.5.1

            | table | row |
        """.trimIndent()

        assertEquals(
            "What's Changed\n• Fix crash on start by @dev in #12\n• Update okhttp to 5.5.1",
            ReleaseNotes.preview(body),
        )
    }

    @Test fun `limits the number of lines`() {
        val body = (1..10).joinToString("\n") { "- item $it" }
        assertEquals(2, ReleaseNotes.preview(body, maxLines = 2)!!.lines().size)
    }

    @Test fun `empty notes have no preview`() {
        assertNull(ReleaseNotes.preview(null))
        assertNull(ReleaseNotes.preview("\n  \n<!-- x -->"))
    }
}
