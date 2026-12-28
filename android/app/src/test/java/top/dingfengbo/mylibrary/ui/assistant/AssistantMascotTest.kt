package top.dingfengbo.mylibrary.ui.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantMascotTest {

    @Test
    fun `fox sleeps after one idle minute and alternates each minute`() {
        assertFalse(sleepingFoxSleeping(0L))
        assertFalse(sleepingFoxSleeping(59_999L))
        assertTrue(sleepingFoxSleeping(60_000L))
        assertTrue(sleepingFoxSleeping(119_999L))
        assertFalse(sleepingFoxSleeping(120_000L))
        assertFalse(sleepingFoxSleeping(179_999L))
        assertTrue(sleepingFoxSleeping(180_000L))
    }
}
