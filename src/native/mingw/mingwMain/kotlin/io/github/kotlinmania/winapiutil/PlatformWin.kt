// port-lint: source win.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.mem.AddressableArrayLocal
import io.github.kotlinmania.rustlang.core.ptr.nullMut
import io.github.kotlinmania.windowssys.windows.win32.foundation.CloseHandle
import io.github.kotlinmania.windowssys.windows.win32.foundation.GENERIC_READ
import io.github.kotlinmania.windowssys.windows.win32.foundation.HANDLE
import io.github.kotlinmania.windowssys.windows.win32.foundation.INVALID_HANDLE_VALUE
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.CreateFileW
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_SHARE_READ
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.OPEN_EXISTING
import io.github.kotlinmania.windowssys.windows.win32.system.console.GetStdHandle
import io.github.kotlinmania.windowssys.windows.win32.system.console.STD_ERROR_HANDLE
import io.github.kotlinmania.windowssys.windows.win32.system.console.STD_INPUT_HANDLE
import io.github.kotlinmania.windowssys.windows.win32.system.console.STD_OUTPUT_HANDLE

internal const val FILE_FLAG_BACKUP_SEMANTICS: UInt = 0x02000000u

@OptIn(ExperimentalUnsignedTypes::class)
private inline fun <R> withWidePath(path: String, block: (Long) -> R): R {
    val wideUnits =
        UShortArray(path.length + 1) { idx ->
            if (idx < path.length) path[idx].code.toUShort() else 0u
        }
    val local = AddressableArrayLocal.fromUShortArray(wideUnits)
    try {
        return block(local.rawAddress)
    } finally {
        kmDealloc(
            local.rawAddress,
            maxOf(1L, local.layout.sizeBytes),
            maxOf(1L, local.layout.alignBytes),
        )
    }
}

// On Windows, open a raw HANDLE for read access from a file path.
internal actual fun openRawHandleForRead(path: String): HANDLE {
    val handle =
        withWidePath(path) { widePtr ->
            CreateFileW(
                widePtr,
                GENERIC_READ,
                FILE_SHARE_READ,
                nullMut().rawAddress,
                OPEN_EXISTING,
                0u,
                nullMut().rawAddress,
            )
        }
    if (handle == INVALID_HANDLE_VALUE) {
        throw RuntimeException("Failed to open file: $path")
    }
    return handle
}

internal actual fun openRawHandleForReadAny(path: String): HANDLE {
    val handle =
        withWidePath(path) { widePtr ->
            CreateFileW(
                widePtr,
                GENERIC_READ,
                FILE_SHARE_READ,
                nullMut().rawAddress,
                OPEN_EXISTING,
                FILE_FLAG_BACKUP_SEMANTICS,
                nullMut().rawAddress,
            )
        }
    if (handle == INVALID_HANDLE_VALUE) {
        throw RuntimeException("Failed to open file: $path")
    }
    return handle
}

internal actual fun getRawHandleFromFile(file: Any): HANDLE =
    throw UnsupportedOperationException("Use fromRawHandle on Kotlin/Native")

internal actual fun stdinRawHandle(): HANDLE = GetStdHandle(STD_INPUT_HANDLE)

internal actual fun stdoutRawHandle(): HANDLE = GetStdHandle(STD_OUTPUT_HANDLE)

internal actual fun stderrRawHandle(): HANDLE = GetStdHandle(STD_ERROR_HANDLE)

internal actual fun closeRawHandle(handle: HANDLE) {
    if (handle != 0L && handle != INVALID_HANDLE_VALUE) {
        CloseHandle(handle)
    }
}
