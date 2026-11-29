// port-lint: source sysinfo.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.mem.AddressableArrayLocal
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.ptr.nullMut
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.windowssys.windows.win32.foundation.GetLastError
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.GetComputerNameExW

@OptIn(ExperimentalUnsignedTypes::class)
internal actual fun getComputerNamePlatform(kind: ComputerNameKind): String {
    val format = kind.toFormat()
    val len1Local = AddressableLocal(0u, PrimitiveLayouts.U32)
    val len1: UInt
    try {
        // First call with null pointer writes the required buffer size (including NUL) to len1.
        GetComputerNameExW(format, nullMut().rawAddress, len1Local.rawAddress)
        val rawLen1 by len1Local
        len1 = rawLen1
    } finally {
        kmDealloc(
            len1Local.rawAddress,
            maxOf(1L, len1Local.layout.sizeBytes),
            maxOf(1L, len1Local.layout.alignBytes),
        )
    }

    val allocLen =
        when (val checked = checkedComputerNameAllocLength(len1)) {
            is Result.Ok<Int, String> -> checked.okValue()
            is Result.Err<Int, String> -> throw RuntimeException(checked.errValue())
        }

    val bufLocal = AddressableArrayLocal.fromUShortArray(UShortArray(allocLen))
    val len2Local = AddressableLocal(len1, PrimitiveLayouts.U32)
    val bufOut: UShortArray
    val len2: UInt
    try {
        val rc = GetComputerNameExW(format, bufLocal.rawAddress, len2Local.rawAddress)
        if (rc == 0) {
            throw RuntimeException("GetComputerNameExW failed (error=${GetLastError()})")
        }
        val rawBuf by bufLocal
        val rawLen2 by len2Local
        bufOut = rawBuf
        len2 = rawLen2
    } finally {
        kmDealloc(
            len2Local.rawAddress,
            maxOf(1L, len2Local.layout.sizeBytes),
            maxOf(1L, len2Local.layout.alignBytes),
        )
        kmDealloc(
            bufLocal.rawAddress,
            maxOf(1L, bufLocal.layout.sizeBytes),
            maxOf(1L, bufLocal.layout.alignBytes),
        )
    }

    return when (val decoded = decodeComputerNameWideBuffer(len1, len2, bufOut)) {
        is Result.Ok<String, String> -> decoded.okValue()
        is Result.Err<String, String> -> throw RuntimeException(decoded.errValue())
    }
}
