// port-lint: tests console.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.windowssys.windows.win32.system.console.CONSOLE_SCREEN_BUFFER_INFO
import io.github.kotlinmania.windowssys.windows.win32.system.console.COORD
import io.github.kotlinmania.windowssys.windows.win32.system.console.SMALL_RECT
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorTest {
    @Test
    fun toFgReturnsCorrectBits() {
        assertEquals(0u, Color.Black.toFg())
        assertEquals(FG_BLUE, Color.Blue.toFg())
        assertEquals(FG_GREEN, Color.Green.toFg())
        assertEquals(FG_RED, Color.Red.toFg())
        assertEquals(FG_CYAN, Color.Cyan.toFg())
        assertEquals(FG_MAGENTA, Color.Magenta.toFg())
        assertEquals(FG_YELLOW, Color.Yellow.toFg())
        assertEquals(FG_WHITE, Color.White.toFg())
    }

    @Test
    fun toBgShiftsFgByFourBits() {
        for (color in Color.entries) {
            val expected = (color.toFg().toInt() shl 4).toUShort()
            assertEquals(expected, color.toBg())
        }
    }

    @Test
    fun fromFgRoundTrips() {
        for (color in Color.entries) {
            val word = color.toFg()
            assertEquals(color, Color.fromFg(word))
        }
    }

    @Test
    fun fromBgRoundTrips() {
        for (color in Color.entries) {
            val word = color.toBg()
            assertEquals(color, Color.fromBg(word))
        }
    }

    @Test
    fun fromFgUnknownBitsResolveToBlack() {
        assertEquals(Color.Black, Color.fromFg(0u))
    }
}

class IntenseTest {
    @Test
    fun toFgReturnsCorrectBits() {
        assertEquals(0u, Intense.No.toFg())
        assertEquals(FG_INTENSITY, Intense.Yes.toFg())
    }

    @Test
    fun toBgShiftsFgByFourBits() {
        for (intense in Intense.entries) {
            val expected = (intense.toFg().toInt() shl 4).toUShort()
            assertEquals(expected, intense.toBg())
        }
    }

    @Test
    fun fromFgRoundTrips() {
        for (intense in Intense.entries) {
            val word = intense.toFg()
            assertEquals(intense, Intense.fromFg(word))
        }
    }

    @Test
    fun fromBgRoundTrips() {
        for (intense in Intense.entries) {
            val word = intense.toBg()
            assertEquals(intense, Intense.fromBg(word))
        }
    }
}

class TextAttributesTest {
    @Test
    fun toWordCombinesAllComponents() {
        val attr =
            TextAttributes(
                fgColor = Color.Cyan,
                fgIntense = Intense.Yes,
                bgColor = Color.Red,
                bgIntense = Intense.No,
            )
        val expected =
            (
                FG_CYAN.toInt() or FG_INTENSITY.toInt() or
                    (FG_RED.toInt() shl 4)
            ).toUShort()
        assertEquals(expected, attr.toWord())
    }

    @Test
    fun fromWordRoundTrips() {
        val original =
            TextAttributes(
                fgColor = Color.Magenta,
                fgIntense = Intense.Yes,
                bgColor = Color.Yellow,
                bgIntense = Intense.Yes,
            )
        val word = original.toWord()
        val restored = TextAttributes.fromWord(word)
        assertEquals(original, restored)
    }

    @Test
    fun cloneProducesIndependentAttributes() {
        val start = TextAttributes(fgColor = Color.Green, fgIntense = Intense.Yes)
        val cur = start.clone()
        cur.fgColor = Color.Red
        cur.fgIntense = Intense.No
        assertEquals(Color.Green, start.fgColor)
        assertEquals(Intense.Yes, start.fgIntense)
    }

    @Test
    fun screenBufferInfoSmallRectAndTypeLayoutsRoundTrip() {
        val zeroed = zeroedConsoleScreenBufferInfo()
        assertEquals(Pair<Short, Short>(0, 0), ScreenBufferInfo(zeroed).size())

        val raw =
            CONSOLE_SCREEN_BUFFER_INFO(
                dwSize = COORD(120, 40),
                dwCursorPosition = COORD(5, 10),
                wAttributes = FG_CYAN or FG_INTENSITY,
                srWindow = SMALL_RECT(Left = 0, Top = 1, Right = 119, Bottom = 39),
                dwMaximumWindowSize = COORD(120, 60),
            )
        val csbiLayout = consoleScreenBufferInfoTypeLayout()
        val csbiBytes = ByteArray(csbiLayout.sizeBytes.toInt())
        csbiLayout.writeBytes(csbiBytes, 0, raw)
        val info = ScreenBufferInfo(csbiLayout.readBytes(csbiBytes, 0)).clone()

        assertEquals(Pair<Short, Short>(120, 40), info.size())
        assertEquals(Pair<Short, Short>(5, 10), info.cursorPosition())
        assertEquals(FG_CYAN or FG_INTENSITY, info.attributes())
        assertEquals(Pair<Short, Short>(120, 60), info.maxWindowSize())
        assertEquals(SmallRect(left = 0, top = 1, right = 119, bottom = 39), info.windowRect())

        val rectLayout = smallRectTypeLayout()
        val rectBytes = ByteArray(rectLayout.sizeBytes.toInt())
        rectLayout.writeBytes(rectBytes, 0, info.windowRect())
        assertEquals(SmallRect(left = 0, top = 1, right = 119, bottom = 39), rectLayout.readBytes(rectBytes, 0))
    }

    @Test
    fun defaultAttributesAreAllBlackNo() {
        val attr = TextAttributes()
        assertEquals(Color.Black, attr.fgColor)
        assertEquals(Intense.No, attr.fgIntense)
        assertEquals(Color.Black, attr.bgColor)
        assertEquals(Intense.No, attr.bgIntense)
        assertEquals(0u, attr.toWord())
    }
}
