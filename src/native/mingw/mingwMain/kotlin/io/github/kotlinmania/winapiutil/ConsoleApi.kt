// port-lint: source console.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.windowssys.windows.win32.foundation.GetLastError
import io.github.kotlinmania.windowssys.windows.win32.system.console.GetConsoleMode
import io.github.kotlinmania.windowssys.windows.win32.system.console.GetConsoleScreenBufferInfo
import io.github.kotlinmania.windowssys.windows.win32.system.console.SetConsoleMode
import io.github.kotlinmania.windowssys.windows.win32.system.console.SetConsoleTextAttribute

internal actual fun getScreenBufferInfo(h: AsHandleRef): ScreenBufferInfo {
    val info = zeroedConsoleScreenBufferInfo()
    val rc = GetConsoleScreenBufferInfo(h.asRaw(), info)
    if (rc == 0) {
        throw RuntimeException("GetConsoleScreenBufferInfo failed (error=${GetLastError()})")
    }
    return ScreenBufferInfo(info)
}

internal actual fun setConsoleTextAttributes(h: AsHandleRef, attributes: UShort) {
    val rc = SetConsoleTextAttribute(h.asRaw(), attributes)
    if (rc == 0) {
        throw RuntimeException("SetConsoleTextAttribute failed (error=${GetLastError()})")
    }
}

internal actual fun getConsoleMode(h: AsHandleRef): UInt {
    val modeLocal = AddressableLocal(0u, PrimitiveLayouts.U32)
    try {
        val rc = GetConsoleMode(h.asRaw(), modeLocal.rawAddress)
        if (rc == 0) {
            throw RuntimeException("GetConsoleMode failed (error=${GetLastError()})")
        }
        val modeValue by modeLocal
        return modeValue
    } finally {
        kmDealloc(
            modeLocal.rawAddress,
            maxOf(1L, modeLocal.layout.sizeBytes),
            maxOf(1L, modeLocal.layout.alignBytes),
        )
    }
}

internal actual fun setConsoleModePlatform(h: AsHandleRef, mode: UInt) {
    val rc = SetConsoleMode(h.asRaw(), mode)
    if (rc == 0) {
        throw RuntimeException("SetConsoleMode failed (error=${GetLastError()})")
    }
}
