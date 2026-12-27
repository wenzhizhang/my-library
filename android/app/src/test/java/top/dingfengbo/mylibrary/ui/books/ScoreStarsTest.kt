package top.dingfengbo.mylibrary.ui.books

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreStarsTest {
    @Test
    fun `whole score fills exactly that many stars`() {
        assertEquals(ScoreStars(9, false), scoreStars(BigDecimal("9.0")))
        assertEquals(ScoreStars(0, false), scoreStars(BigDecimal("0")))
    }

    @Test
    fun `fraction fills half of the next star`() {
        assertEquals(ScoreStars(9, true), scoreStars(BigDecimal("9.4")))
        assertEquals(ScoreStars(0, true), scoreStars(BigDecimal("0.4")))
        assertEquals(ScoreStars(10, false), scoreStars(BigDecimal("10")))
    }

    @Test
    fun `score is clamped to ten stars`() {
        assertEquals(ScoreStars(10, false), scoreStars(BigDecimal("12.5")))
        assertEquals(ScoreStars(0, false), scoreStars(BigDecimal("-1")))
    }
}
