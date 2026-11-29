// port-lint: source console.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.intrinsics.kmAllocZeroed
import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.windowssys.windows.win32.system.console.CONSOLE_SCREEN_BUFFER_INFO
import io.github.kotlinmania.windowssys.windows.win32.system.console.COORD
import io.github.kotlinmania.windowssys.windows.win32.system.console.FOREGROUND_BLUE
import io.github.kotlinmania.windowssys.windows.win32.system.console.FOREGROUND_GREEN
import io.github.kotlinmania.windowssys.windows.win32.system.console.FOREGROUND_INTENSITY
import io.github.kotlinmania.windowssys.windows.win32.system.console.FOREGROUND_RED
import io.github.kotlinmania.windowssys.windows.win32.system.console.SMALL_RECT
import io.github.kotlinmania.windowssys.windows.win32.system.console.ENABLE_VIRTUAL_TERMINAL_PROCESSING as WIN32_ENABLE_VIRTUAL_TERMINAL_PROCESSING

// Foreground color bit flags matching the Windows console API.
internal const val FG_BLUE: UShort = FOREGROUND_BLUE
internal const val FG_GREEN: UShort = FOREGROUND_GREEN
internal const val FG_INTENSITY: UShort = FOREGROUND_INTENSITY
internal const val FG_RED: UShort = FOREGROUND_RED

internal const val FG_CYAN: UShort = 3u
internal const val FG_MAGENTA: UShort = 5u
internal const val FG_YELLOW: UShort = 6u
internal const val FG_WHITE: UShort = 7u

/**
 * Query the given handle for information about the console's screen
 * buffer.
 *
 * The given handle should represent a console. Otherwise, an error is
 * returned.
 *
 * This corresponds to calling `GetConsoleScreenBufferInfo`.
 */
public fun screenBufferInfo(h: AsHandleRef): ScreenBufferInfo = getScreenBufferInfo(h)

internal expect fun getScreenBufferInfo(h: AsHandleRef): ScreenBufferInfo

/**
 * Set the text attributes of the console represented by the given
 * handle.
 *
 * This corresponds to calling `SetConsoleTextAttribute`.
 */
public fun setTextAttributes(h: AsHandleRef, attributes: UShort) {
    setConsoleTextAttributes(h, attributes)
}

internal expect fun setConsoleTextAttributes(h: AsHandleRef, attributes: UShort)

/**
 * Query the mode of the console represented by the given handle.
 *
 * This corresponds to calling `GetConsoleMode`, which describes the return
 * value.
 */
public fun consoleMode(h: AsHandleRef): UInt = getConsoleMode(h)

public fun mode(h: AsHandleRef): UInt = consoleMode(h)

internal expect fun getConsoleMode(h: AsHandleRef): UInt

/**
 * Set the mode of the console represented by the given handle.
 *
 * This corresponds to calling `SetConsoleMode`, which describes the format
 * of the mode parameter.
 */
public fun setConsoleMode(h: AsHandleRef, mode: UInt) {
    setConsoleModePlatform(h, mode)
}

public fun setMode(h: AsHandleRef, mode: UInt) {
    setConsoleMode(h, mode)
}

internal expect fun setConsoleModePlatform(h: AsHandleRef, mode: UInt)

/**
 * Represents console screen buffer information such as size, cursor
 * position and styling attributes.
 *
 * This wraps a [CONSOLE_SCREEN_BUFFER_INFO].
 */
public class ScreenBufferInfo internal constructor(
    internal val sizeX: Short,
    internal val sizeY: Short,
    internal val cursorX: Short,
    internal val cursorY: Short,
    internal val attributesValue: UShort,
    internal val maxWindowX: Short,
    internal val maxWindowY: Short,
    internal val srWindowLeft: Short,
    internal val srWindowTop: Short,
    internal val srWindowRight: Short,
    internal val srWindowBottom: Short,
) {
    internal constructor(raw: CONSOLE_SCREEN_BUFFER_INFO) : this(
        sizeX = raw.dwSize.X,
        sizeY = raw.dwSize.Y,
        cursorX = raw.dwCursorPosition.X,
        cursorY = raw.dwCursorPosition.Y,
        attributesValue = raw.wAttributes,
        maxWindowX = raw.dwMaximumWindowSize.X,
        maxWindowY = raw.dwMaximumWindowSize.Y,
        srWindowLeft = raw.srWindow.Left,
        srWindowTop = raw.srWindow.Top,
        srWindowRight = raw.srWindow.Right,
        srWindowBottom = raw.srWindow.Bottom,
    )

    public fun clone(): ScreenBufferInfo =
        ScreenBufferInfo(
            sizeX = sizeX,
            sizeY = sizeY,
            cursorX = cursorX,
            cursorY = cursorY,
            attributesValue = attributesValue,
            maxWindowX = maxWindowX,
            maxWindowY = maxWindowY,
            srWindowLeft = srWindowLeft,
            srWindowTop = srWindowTop,
            srWindowRight = srWindowRight,
            srWindowBottom = srWindowBottom,
        )

    /**
     * Returns the size of the console screen buffer, in character
     * columns and rows.
     *
     * This corresponds to `dwSize`.
     */
    public fun size(): Pair<Short, Short> = Pair(sizeX, sizeY)

    /**
     * Returns the position of the cursor in terms of column and row
     * coordinates of the console screen buffer.
     *
     * This corresponds to `dwCursorPosition`.
     */
    public fun cursorPosition(): Pair<Short, Short> = Pair(cursorX, cursorY)

    /**
     * Returns the character attributes associated with this console.
     *
     * This corresponds to `wAttributes`.
     */
    public fun attributes(): UShort = attributesValue

    /**
     * Returns the maximum size of the console window, in character
     * columns and rows, given the current screen buffer size and font
     * and the screen size.
     *
     * This corresponds to `dwMaximumWindowSize`.
     */
    public fun maxWindowSize(): Pair<Short, Short> = Pair(maxWindowX, maxWindowY)

    /**
     * Returns the console screen buffer coordinates of the upper-left
     * and lower-right corners of the display window.
     *
     * This corresponds to `srWindow`.
     */
    public fun windowRect(): SmallRect =
        SmallRect(
            left = srWindowLeft,
            top = srWindowTop,
            right = srWindowRight,
            bottom = srWindowBottom,
        )
}

/**
 * Defines the coordinates of the upper left and lower right corners of
 * a rectangle.
 *
 * This corresponds to [SMALL_RECT].
 */
public data class SmallRect(
    public val left: Short,
    public val top: Short,
    public val right: Short,
    public val bottom: Short,
)

/**
 * A Windows console.
 *
 * This represents a very limited set of functionality available to a
 * Windows console. In particular, it can only change text attributes
 * such as color and intensity.
 *
 * There is no way to "write" to this console. Simply write to stdout
 * or stderr instead, while interleaving instructions to the console
 * to change text attributes.
 *
 * A common pitfall when using a console is to forget to flush writes
 * to stdout before setting new text attributes.
 *
 * # Example
 * ```kotlin
 * val con = Console.stdout()
 * con.fg(Intense.Yes, Color.Cyan)
 * println("This text will be intense cyan.")
 * con.reset()
 * println("This text will be normal.")
 * ```
 */
public class Console internal constructor(
    private val kind: HandleKind,
    private val startAttr: TextAttributes,
    private var curAttr: TextAttributes,
) {
    /**
     * Apply the current text attributes.
     */
    private fun set() {
        setTextAttributes(kind.handle(), curAttr.toWord())
    }

    /**
     * Apply the given intensity and color attributes to the console
     * foreground.
     */
    public fun fg(intense: Intense, color: Color) {
        curAttr.fgColor = color
        curAttr.fgIntense = intense
        set()
    }

    /**
     * Apply the given intensity and color attributes to the console
     * background.
     */
    public fun bg(intense: Intense, color: Color) {
        curAttr.bgColor = color
        curAttr.bgIntense = intense
        set()
    }

    /**
     * Reset the console text attributes to their original settings.
     *
     * The original settings correspond to the text attributes on the
     * console when this [Console] value was created.
     */
    public fun reset() {
        curAttr = startAttr.clone()
        set()
    }

    /**
     * Toggle virtual terminal processing.
     *
     * When virtual terminal processing is enabled, characters emitted
     * to the console are parsed for VT100 and similar control
     * character sequences that control color and other similar
     * operations.
     */
    public fun setVirtualTerminalProcessing(yes: Boolean) {
        val vt = ENABLE_VIRTUAL_TERMINAL_PROCESSING

        val handle = kind.handle()
        val oldMode = mode(handle)
        val newMode = if (yes) oldMode or vt else oldMode and vt.inv()
        if (oldMode == newMode) {
            return
        }
        setMode(handle, newMode)
    }

    public companion object {
        /**
         * Create a new Console to stdout.
         */
        public fun stdout(): Console = createForStream(HandleKind.Stdout)

        /**
         * Create a new Console to stderr.
         */
        public fun stderr(): Console = createForStream(HandleKind.Stderr)

        private fun createForStream(kind: HandleKind): Console {
            val h = kind.handle()
            val info = screenBufferInfo(h)
            val attr = TextAttributes.fromWord(info.attributes())
            return Console(kind, attr, attr.clone())
        }
    }
}

internal enum class HandleKind {
    Stdout,
    Stderr,
    ;

    internal fun handle(): HandleRef =
        when (this) {
            Stdout -> HandleRef.stdout()
            Stderr -> HandleRef.stderr()
        }
}

/**
 * A representation of text attributes for the Windows console.
 */
internal data class TextAttributes(
    var fgColor: Color = Color.Black,
    var fgIntense: Intense = Intense.No,
    var bgColor: Color = Color.Black,
    var bgIntense: Intense = Intense.No,
) {
    internal fun clone(): TextAttributes =
        TextAttributes(
            fgColor = fgColor,
            fgIntense = fgIntense,
            bgColor = bgColor,
            bgIntense = bgIntense,
        )

    internal fun toWord(): UShort {
        var w: UShort = 0u
        w = w or fgColor.toFg()
        w = w or fgIntense.toFg()
        w = w or bgColor.toBg()
        w = w or bgIntense.toBg()
        return w
    }

    internal companion object {
        internal fun fromWord(word: UShort): TextAttributes =
            TextAttributes(
                fgColor = Color.fromFg(word),
                fgIntense = Intense.fromFg(word),
                bgColor = Color.fromBg(word),
                bgIntense = Intense.fromBg(word),
            )
    }
}

/**
 * Whether to use intense colors or not.
 */
public enum class Intense {
    Yes,
    No,
    ;

    internal fun toBg(): UShort = (toFg().toUInt() shl 4).toUShort()

    internal fun toFg(): UShort =
        when (this) {
            No -> 0u
            Yes -> FG_INTENSITY
        }

    internal companion object {
        internal fun fromFg(word: UShort): Intense =
            if ((word and FG_INTENSITY) > 0u) Yes else No

        internal fun fromBg(word: UShort): Intense =
            fromFg((word.toUInt() shr 4).toUShort())
    }
}

/**
 * The set of available colors for use with a Windows console.
 */
public enum class Color {
    Black,
    Blue,
    Green,
    Red,
    Cyan,
    Magenta,
    Yellow,
    White,
    ;

    internal fun toBg(): UShort = (toFg().toUInt() shl 4).toUShort()

    internal fun toFg(): UShort =
        when (this) {
            Black -> 0u
            Blue -> FG_BLUE
            Green -> FG_GREEN
            Red -> FG_RED
            Cyan -> FG_CYAN
            Magenta -> FG_MAGENTA
            Yellow -> FG_YELLOW
            White -> FG_WHITE
        }

    internal companion object {
        internal fun fromFg(word: UShort): Color {
            val bits = word and 0b111u
            return when (bits) {
                FG_BLUE -> Blue
                FG_GREEN -> Green
                FG_RED -> Red
                FG_CYAN -> Cyan
                FG_MAGENTA -> Magenta
                FG_YELLOW -> Yellow
                FG_WHITE -> White
                else -> Black
            }
        }

        internal fun fromBg(word: UShort): Color =
            fromFg((word.toUInt() shr 4).toUShort())
    }
}

internal const val ENABLE_VIRTUAL_TERMINAL_PROCESSING: UInt = WIN32_ENABLE_VIRTUAL_TERMINAL_PROCESSING

internal fun smallRectTypeLayout(): TypeLayout<SmallRect> =
    object : TypeLayout<SmallRect> {
        override val alignBytes: Long = 2L
        override val sizeBytes: Long = 8L

        override fun readNative(addr: Long): SmallRect =
            SmallRect(
                left = PrimitiveLayouts.I16.readNative(addr),
                top = PrimitiveLayouts.I16.readNative(addr + 2L),
                right = PrimitiveLayouts.I16.readNative(addr + 4L),
                bottom = PrimitiveLayouts.I16.readNative(addr + 6L),
            )

        override fun writeNative(addr: Long, value: SmallRect) {
            PrimitiveLayouts.I16.writeNative(addr, value.left)
            PrimitiveLayouts.I16.writeNative(addr + 2L, value.top)
            PrimitiveLayouts.I16.writeNative(addr + 4L, value.right)
            PrimitiveLayouts.I16.writeNative(addr + 6L, value.bottom)
        }

        override fun readBytes(buf: ByteArray, offset: Int): SmallRect =
            SmallRect(
                left = PrimitiveLayouts.I16.readBytes(buf, offset),
                top = PrimitiveLayouts.I16.readBytes(buf, offset + 2),
                right = PrimitiveLayouts.I16.readBytes(buf, offset + 4),
                bottom = PrimitiveLayouts.I16.readBytes(buf, offset + 6),
            )

        override fun writeBytes(buf: ByteArray, offset: Int, value: SmallRect) {
            PrimitiveLayouts.I16.writeBytes(buf, offset, value.left)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 2, value.top)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 4, value.right)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 6, value.bottom)
        }
    }

internal fun consoleScreenBufferInfoTypeLayout(): TypeLayout<CONSOLE_SCREEN_BUFFER_INFO> =
    object : TypeLayout<CONSOLE_SCREEN_BUFFER_INFO> {
        override val alignBytes: Long = 2L
        override val sizeBytes: Long = 22L

        override fun readNative(addr: Long): CONSOLE_SCREEN_BUFFER_INFO =
            CONSOLE_SCREEN_BUFFER_INFO(
                dwSize =
                    COORD(
                        X = PrimitiveLayouts.I16.readNative(addr),
                        Y = PrimitiveLayouts.I16.readNative(addr + 2L),
                    ),
                dwCursorPosition =
                    COORD(
                        X = PrimitiveLayouts.I16.readNative(addr + 4L),
                        Y = PrimitiveLayouts.I16.readNative(addr + 6L),
                    ),
                wAttributes = PrimitiveLayouts.U16.readNative(addr + 8L),
                srWindow =
                    SMALL_RECT(
                        Left = PrimitiveLayouts.I16.readNative(addr + 10L),
                        Top = PrimitiveLayouts.I16.readNative(addr + 12L),
                        Right = PrimitiveLayouts.I16.readNative(addr + 14L),
                        Bottom = PrimitiveLayouts.I16.readNative(addr + 16L),
                    ),
                dwMaximumWindowSize =
                    COORD(
                        X = PrimitiveLayouts.I16.readNative(addr + 18L),
                        Y = PrimitiveLayouts.I16.readNative(addr + 20L),
                    ),
            )

        override fun writeNative(addr: Long, value: CONSOLE_SCREEN_BUFFER_INFO) {
            PrimitiveLayouts.I16.writeNative(addr, value.dwSize.X)
            PrimitiveLayouts.I16.writeNative(addr + 2L, value.dwSize.Y)
            PrimitiveLayouts.I16.writeNative(addr + 4L, value.dwCursorPosition.X)
            PrimitiveLayouts.I16.writeNative(addr + 6L, value.dwCursorPosition.Y)
            PrimitiveLayouts.U16.writeNative(addr + 8L, value.wAttributes)
            PrimitiveLayouts.I16.writeNative(addr + 10L, value.srWindow.Left)
            PrimitiveLayouts.I16.writeNative(addr + 12L, value.srWindow.Top)
            PrimitiveLayouts.I16.writeNative(addr + 14L, value.srWindow.Right)
            PrimitiveLayouts.I16.writeNative(addr + 16L, value.srWindow.Bottom)
            PrimitiveLayouts.I16.writeNative(addr + 18L, value.dwMaximumWindowSize.X)
            PrimitiveLayouts.I16.writeNative(addr + 20L, value.dwMaximumWindowSize.Y)
        }

        override fun readBytes(buf: ByteArray, offset: Int): CONSOLE_SCREEN_BUFFER_INFO =
            CONSOLE_SCREEN_BUFFER_INFO(
                dwSize =
                    COORD(
                        X = PrimitiveLayouts.I16.readBytes(buf, offset),
                        Y = PrimitiveLayouts.I16.readBytes(buf, offset + 2),
                    ),
                dwCursorPosition =
                    COORD(
                        X = PrimitiveLayouts.I16.readBytes(buf, offset + 4),
                        Y = PrimitiveLayouts.I16.readBytes(buf, offset + 6),
                    ),
                wAttributes = PrimitiveLayouts.U16.readBytes(buf, offset + 8),
                srWindow =
                    SMALL_RECT(
                        Left = PrimitiveLayouts.I16.readBytes(buf, offset + 10),
                        Top = PrimitiveLayouts.I16.readBytes(buf, offset + 12),
                        Right = PrimitiveLayouts.I16.readBytes(buf, offset + 14),
                        Bottom = PrimitiveLayouts.I16.readBytes(buf, offset + 16),
                    ),
                dwMaximumWindowSize =
                    COORD(
                        X = PrimitiveLayouts.I16.readBytes(buf, offset + 18),
                        Y = PrimitiveLayouts.I16.readBytes(buf, offset + 20),
                    ),
            )

        override fun writeBytes(buf: ByteArray, offset: Int, value: CONSOLE_SCREEN_BUFFER_INFO) {
            PrimitiveLayouts.I16.writeBytes(buf, offset, value.dwSize.X)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 2, value.dwSize.Y)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 4, value.dwCursorPosition.X)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 6, value.dwCursorPosition.Y)
            PrimitiveLayouts.U16.writeBytes(buf, offset + 8, value.wAttributes)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 10, value.srWindow.Left)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 12, value.srWindow.Top)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 14, value.srWindow.Right)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 16, value.srWindow.Bottom)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 18, value.dwMaximumWindowSize.X)
            PrimitiveLayouts.I16.writeBytes(buf, offset + 20, value.dwMaximumWindowSize.Y)
        }
    }

internal fun zeroedConsoleScreenBufferInfo(): CONSOLE_SCREEN_BUFFER_INFO {
    val layout = consoleScreenBufferInfoTypeLayout()
    val addr = kmAllocZeroed(layout.sizeBytes, layout.alignBytes)
    try {
        return layout.readNative(addr)
    } finally {
        kmDealloc(addr, layout.sizeBytes, layout.alignBytes)
    }
}
