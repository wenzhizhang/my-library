package top.dingfengbo.mylibrary.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthorDisplayNameTest {
    @Test
    fun `identical names are shown once`() {
        assertEquals("陈寿", authorDisplayName("陈寿", "陈寿"))
        assertEquals("陈寿", authorDisplayName(" 陈寿 ", "陈寿"))
    }

    @Test
    fun `distinct names keep both`() {
        assertEquals("鲁迅 周树人", authorDisplayName("鲁迅", "周树人"))
    }

    @Test
    fun `blank names fall back to the other`() {
        assertEquals("陈寿", authorDisplayName("  ", "陈寿"))
        assertEquals("陈寿", authorDisplayName("陈寿", null))
    }
}
