// port-lint: source file.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.windowssys.windows.win32.foundation.GetLastError
import io.github.kotlinmania.windowssys.windows.win32.foundation.NO_ERROR
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.GetFileInformationByHandle
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.GetFileType

internal actual fun getFileInformation(h: AsHandleRef): Information {
    val info = zeroedByHandleFileInformation()
    val rc = GetFileInformationByHandle(h.asRaw(), info)
    if (rc == 0) {
        throw RuntimeException("GetFileInformationByHandle failed (error=${GetLastError()})")
    }
    return Information(info)
}

internal actual fun getFileType(h: AsHandleRef): FileType {
    val rc = GetFileType(h.asRaw())
    if (rc == FILE_TYPE_UNKNOWN && GetLastError() != NO_ERROR) {
        throw RuntimeException("GetFileType failed (error=${GetLastError()})")
    }
    return FileType(rc)
}
