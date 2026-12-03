package dev.mayurjain.reporadar.core.domain

import dev.mayurjain.reporadar.core.domain.format.CompactNumber
import org.junit.Assert.assertEquals
import org.junit.Test

class CompactNumberTest {
    @Test fun `small numbers are exact`() {
        assertEquals("0", CompactNumber.format(0))
        assertEquals("999", CompactNumber.format(999))
    }

    @Test fun `thousands get one decimal and drop a trailing zero`() {
        assertEquals("1k", CompactNumber.format(1_000))
        assertEquals("1.2k", CompactNumber.format(1_234))
        assertEquals("53.8k", CompactNumber.format(53_756))
        assertEquals("100k", CompactNumber.format(99_960))
    }

    @Test fun `hundreds of thousands have no decimal`() {
        assertEquals("145k", CompactNumber.format(145_320))
        assertEquals("999k", CompactNumber.format(999_499))
    }

    @Test fun `millions roll over instead of showing 1000k`() {
        assertEquals("1M", CompactNumber.format(999_500))
        assertEquals("1.1M", CompactNumber.format(1_100_000))
    }

    @Test fun `negative numbers keep their sign`() {
        assertEquals("-1.5k", CompactNumber.format(-1_500))
    }
}
