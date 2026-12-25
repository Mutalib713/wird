package com.mosman.wird

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.mushafLineSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A line of the Qur'an stays on the screen whatever the text size: the phone's, and the app's own. */
class MushafLineSizeTest {
    private val base = 23.sp
    private val phoneTextSizes = listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)

    /** How wide a line that is [natural] wide at the base size comes out at [size]. */
    private fun Density.widthAt(size: TextUnit, natural: Float) = natural * size.toPx() / base.toPx()

    private fun atEveryTextSize(check: Density.(Float) -> Unit) =
        phoneTextSizes.forEach { Density(density = 2f, fontScale = it).check(it) }

    @Test
    fun `a line that is too wide comes out at the width it was given`() = atEveryTextSize { scale ->
        val size = mushafLineSize(base, natural = 1000f, target = 600f, widest = 640f)
        assertEquals("text size $scale", 600f, widthAt(size, 1000f), 2f)
    }

    @Test
    fun `the largest ayah size never pushes a word off the line`() = atEveryTextSize { scale ->
        val size = mushafLineSize(base, natural = 1000f, target = 600f, widest = 640f, enlarge = 32f / 24f)
        assertTrue("text size $scale", widthAt(size, 1000f) <= 642f)
    }

    @Test
    fun `a short line still grows with the ayah size`() = atEveryTextSize { scale ->
        val size = mushafLineSize(base, natural = 300f, target = 600f, widest = 640f, enlarge = 32f / 24f)
        assertEquals("text size $scale", 400f, widthAt(size, 300f), 2f)
    }

    @Test
    fun `a line that already fits keeps its size`() = atEveryTextSize { scale ->
        val size = mushafLineSize(base, natural = 500f, target = 600f, widest = 640f)
        assertEquals("text size $scale", 500f, widthAt(size, 500f), 2f)
    }

    /** The trap itself. If this ever fails, Android has changed and the sum could be done in sp again. */
    @Test
    fun `at twice the text size, 60 percent of the sp is more than 60 percent of the width`() =
        with(Density(density = 2f, fontScale = 2f)) {
            assertTrue(widthAt(base * 0.6f, 1000f) > 640f)
        }
}
