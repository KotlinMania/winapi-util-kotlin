// port-lint: source file.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.intrinsics.kmAllocZeroed
import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.windowssys.windows.win32.foundation.FILETIME
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.BY_HANDLE_FILE_INFORMATION
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_ATTRIBUTE_HIDDEN as WIN32_FILE_ATTRIBUTE_HIDDEN
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_TYPE_CHAR as WIN32_FILE_TYPE_CHAR
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_TYPE_DISK as WIN32_FILE_TYPE_DISK
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_TYPE_PIPE as WIN32_FILE_TYPE_PIPE
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FILE_TYPE_UNKNOWN as WIN32_FILE_TYPE_UNKNOWN

public const val FILE_ATTRIBUTE_HIDDEN: ULong = 2uL

/**
 * Return various pieces of information about a file.
 *
 * This includes information such as a file's size, unique identifier and
 * time related fields.
 *
 * This corresponds to calling `GetFileInformationByHandle`.
 */
public fun information(h: AsHandleRef): Information = getFileInformation(h)

internal expect fun getFileInformation(h: AsHandleRef): Information

/**
 * Returns the file type of the given handle.
 *
 * If there was a problem querying the file type, then an error is returned.
 *
 * This corresponds to calling `GetFileType`.
 */
public fun typ(h: AsHandleRef): FileType = getFileType(h)

internal expect fun getFileType(h: AsHandleRef): FileType

/**
 * Returns true if and only if the given file attributes contain the
 * `FILE_ATTRIBUTE_HIDDEN` attribute.
 */
public fun isHidden(fileAttributes: ULong): Boolean =
    (fileAttributes and WIN32_FILE_ATTRIBUTE_HIDDEN.toULong()) > 0uL

/**
 * Represents file information such as creation time, file size, etc.
 *
 * This wraps a [BY_HANDLE_FILE_INFORMATION].
 */
public class Information internal constructor(
    internal val fileAttributesValue: UInt,
    internal val creationTime: FILETIME,
    internal val lastAccessTime: FILETIME,
    internal val lastWriteTime: FILETIME,
    internal val volumeSerialNumberValue: UInt,
    internal val fileSizeHigh: UInt,
    internal val fileSizeLow: UInt,
    internal val numberOfLinksValue: UInt,
    internal val fileIndexHigh: UInt,
    internal val fileIndexLow: UInt,
) {
    internal constructor(raw: BY_HANDLE_FILE_INFORMATION) : this(
        fileAttributesValue = raw.dwFileAttributes,
        creationTime =
            FILETIME(
                dwLowDateTime = raw.ftCreationTime.dwLowDateTime,
                dwHighDateTime = raw.ftCreationTime.dwHighDateTime,
            ),
        lastAccessTime =
            FILETIME(
                dwLowDateTime = raw.ftLastAccessTime.dwLowDateTime,
                dwHighDateTime = raw.ftLastAccessTime.dwHighDateTime,
            ),
        lastWriteTime =
            FILETIME(
                dwLowDateTime = raw.ftLastWriteTime.dwLowDateTime,
                dwHighDateTime = raw.ftLastWriteTime.dwHighDateTime,
            ),
        volumeSerialNumberValue = raw.dwVolumeSerialNumber,
        fileSizeHigh = raw.nFileSizeHigh,
        fileSizeLow = raw.nFileSizeLow,
        numberOfLinksValue = raw.nNumberOfLinks,
        fileIndexHigh = raw.nFileIndexHigh,
        fileIndexLow = raw.nFileIndexLow,
    )

    public fun clone(): Information =
        Information(
            fileAttributesValue = fileAttributesValue,
            creationTime = FILETIME(creationTime.dwLowDateTime, creationTime.dwHighDateTime),
            lastAccessTime = FILETIME(lastAccessTime.dwLowDateTime, lastAccessTime.dwHighDateTime),
            lastWriteTime = FILETIME(lastWriteTime.dwLowDateTime, lastWriteTime.dwHighDateTime),
            volumeSerialNumberValue = volumeSerialNumberValue,
            fileSizeHigh = fileSizeHigh,
            fileSizeLow = fileSizeLow,
            numberOfLinksValue = numberOfLinksValue,
            fileIndexHigh = fileIndexHigh,
            fileIndexLow = fileIndexLow,
        )

    /**
     * Returns file attributes.
     *
     * This corresponds to `dwFileAttributes`.
     */
    public fun fileAttributes(): ULong = fileAttributesValue.toULong()

    /**
     * Returns true if and only if this file information has the
     * `FILE_ATTRIBUTE_HIDDEN` attribute.
     */
    public fun isHidden(): Boolean = isHidden(fileAttributes())

    /**
     * Return the creation time, if one exists.
     *
     * This corresponds to `ftCreationTime`.
     */
    public fun creationTime(): ULong? = filetimeToU64(creationTime)

    /**
     * Return the last access time, if one exists.
     *
     * This corresponds to `ftLastAccessTime`.
     */
    public fun lastAccessTime(): ULong? = filetimeToU64(lastAccessTime)

    /**
     * Return the last write time, if one exists.
     *
     * This corresponds to `ftLastWriteTime`.
     */
    public fun lastWriteTime(): ULong? = filetimeToU64(lastWriteTime)

    /**
     * Return the serial number of the volume that the file is on.
     *
     * This corresponds to `dwVolumeSerialNumber`.
     */
    public fun volumeSerialNumber(): ULong = volumeSerialNumberValue.toULong()

    /**
     * Return the file size, in bytes.
     *
     * This corresponds to `nFileSizeHigh` and `nFileSizeLow`.
     */
    public fun fileSize(): ULong =
        (fileSizeHigh.toULong() shl 32) or fileSizeLow.toULong()

    /**
     * Return the number of links to this file.
     *
     * This corresponds to `nNumberOfLinks`.
     */
    public fun numberOfLinks(): ULong = numberOfLinksValue.toULong()

    /**
     * Return the index of this file. The index of a file is a
     * purportedly unique identifier for a file within a particular
     * volume.
     */
    public fun fileIndex(): ULong =
        (fileIndexHigh.toULong() shl 32) or fileIndexLow.toULong()
}

/**
 * Represents a Windows file type.
 *
 * This wraps the result of `GetFileType`.
 */
public class FileType internal constructor(
    internal val rawValue: UInt,
) {
    public fun clone(): FileType = FileType(rawValue)

    /**
     * Returns true if this type represents a character file, which is
     * typically an LPT device or a console.
     */
    public fun isChar(): Boolean = rawValue == FILE_TYPE_CHAR

    /**
     * Returns true if this type represents a disk file.
     */
    public fun isDisk(): Boolean = rawValue == FILE_TYPE_DISK

    /**
     * Returns true if this type represents a socket, named pipe or an
     * anonymous pipe.
     */
    public fun isPipe(): Boolean = rawValue == FILE_TYPE_PIPE

    /**
     * Returns true if this type is not known.
     *
     * Note that this never corresponds to a failure.
     */
    public fun isUnknown(): Boolean = rawValue == FILE_TYPE_UNKNOWN
}

internal const val FILE_TYPE_CHAR: UInt = WIN32_FILE_TYPE_CHAR
internal const val FILE_TYPE_DISK: UInt = WIN32_FILE_TYPE_DISK
internal const val FILE_TYPE_PIPE: UInt = WIN32_FILE_TYPE_PIPE
internal const val FILE_TYPE_UNKNOWN: UInt = WIN32_FILE_TYPE_UNKNOWN

internal fun filetimeToU64(t: FILETIME): ULong? {
    val v = (t.dwHighDateTime.toULong() shl 32) or t.dwLowDateTime.toULong()
    return if (v == 0uL) null else v
}

internal fun fileTypeLayout(): TypeLayout<FileType> =
    object : TypeLayout<FileType> {
        override val alignBytes: Long = 4L
        override val sizeBytes: Long = 4L

        override fun readNative(addr: Long): FileType =
            FileType(PrimitiveLayouts.U32.readNative(addr))

        override fun writeNative(addr: Long, value: FileType) {
            PrimitiveLayouts.U32.writeNative(addr, value.rawValue)
        }

        override fun readBytes(buf: ByteArray, offset: Int): FileType =
            FileType(PrimitiveLayouts.U32.readBytes(buf, offset))

        override fun writeBytes(buf: ByteArray, offset: Int, value: FileType) {
            PrimitiveLayouts.U32.writeBytes(buf, offset, value.rawValue)
        }
    }

internal fun byHandleFileInformationTypeLayout(): TypeLayout<BY_HANDLE_FILE_INFORMATION> =
    object : TypeLayout<BY_HANDLE_FILE_INFORMATION> {
        override val alignBytes: Long = 4L
        override val sizeBytes: Long = 52L

        override fun readNative(addr: Long): BY_HANDLE_FILE_INFORMATION =
            BY_HANDLE_FILE_INFORMATION(
                dwFileAttributes = PrimitiveLayouts.U32.readNative(addr),
                ftCreationTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readNative(addr + 4L),
                        dwHighDateTime = PrimitiveLayouts.U32.readNative(addr + 8L),
                    ),
                ftLastAccessTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readNative(addr + 12L),
                        dwHighDateTime = PrimitiveLayouts.U32.readNative(addr + 16L),
                    ),
                ftLastWriteTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readNative(addr + 20L),
                        dwHighDateTime = PrimitiveLayouts.U32.readNative(addr + 24L),
                    ),
                dwVolumeSerialNumber = PrimitiveLayouts.U32.readNative(addr + 28L),
                nFileSizeHigh = PrimitiveLayouts.U32.readNative(addr + 32L),
                nFileSizeLow = PrimitiveLayouts.U32.readNative(addr + 36L),
                nNumberOfLinks = PrimitiveLayouts.U32.readNative(addr + 40L),
                nFileIndexHigh = PrimitiveLayouts.U32.readNative(addr + 44L),
                nFileIndexLow = PrimitiveLayouts.U32.readNative(addr + 48L),
            )

        override fun writeNative(addr: Long, value: BY_HANDLE_FILE_INFORMATION) {
            PrimitiveLayouts.U32.writeNative(addr, value.dwFileAttributes)
            PrimitiveLayouts.U32.writeNative(addr + 4L, value.ftCreationTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 8L, value.ftCreationTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 12L, value.ftLastAccessTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 16L, value.ftLastAccessTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 20L, value.ftLastWriteTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 24L, value.ftLastWriteTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeNative(addr + 28L, value.dwVolumeSerialNumber)
            PrimitiveLayouts.U32.writeNative(addr + 32L, value.nFileSizeHigh)
            PrimitiveLayouts.U32.writeNative(addr + 36L, value.nFileSizeLow)
            PrimitiveLayouts.U32.writeNative(addr + 40L, value.nNumberOfLinks)
            PrimitiveLayouts.U32.writeNative(addr + 44L, value.nFileIndexHigh)
            PrimitiveLayouts.U32.writeNative(addr + 48L, value.nFileIndexLow)
        }

        override fun readBytes(buf: ByteArray, offset: Int): BY_HANDLE_FILE_INFORMATION =
            BY_HANDLE_FILE_INFORMATION(
                dwFileAttributes = PrimitiveLayouts.U32.readBytes(buf, offset),
                ftCreationTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 4),
                        dwHighDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 8),
                    ),
                ftLastAccessTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 12),
                        dwHighDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 16),
                    ),
                ftLastWriteTime =
                    FILETIME(
                        dwLowDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 20),
                        dwHighDateTime = PrimitiveLayouts.U32.readBytes(buf, offset + 24),
                    ),
                dwVolumeSerialNumber = PrimitiveLayouts.U32.readBytes(buf, offset + 28),
                nFileSizeHigh = PrimitiveLayouts.U32.readBytes(buf, offset + 32),
                nFileSizeLow = PrimitiveLayouts.U32.readBytes(buf, offset + 36),
                nNumberOfLinks = PrimitiveLayouts.U32.readBytes(buf, offset + 40),
                nFileIndexHigh = PrimitiveLayouts.U32.readBytes(buf, offset + 44),
                nFileIndexLow = PrimitiveLayouts.U32.readBytes(buf, offset + 48),
            )

        override fun writeBytes(buf: ByteArray, offset: Int, value: BY_HANDLE_FILE_INFORMATION) {
            PrimitiveLayouts.U32.writeBytes(buf, offset, value.dwFileAttributes)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 4, value.ftCreationTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 8, value.ftCreationTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 12, value.ftLastAccessTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 16, value.ftLastAccessTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 20, value.ftLastWriteTime.dwLowDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 24, value.ftLastWriteTime.dwHighDateTime)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 28, value.dwVolumeSerialNumber)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 32, value.nFileSizeHigh)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 36, value.nFileSizeLow)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 40, value.nNumberOfLinks)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 44, value.nFileIndexHigh)
            PrimitiveLayouts.U32.writeBytes(buf, offset + 48, value.nFileIndexLow)
        }
    }

internal fun zeroedByHandleFileInformation(): BY_HANDLE_FILE_INFORMATION {
    val layout = byHandleFileInformationTypeLayout()
    val addr = kmAllocZeroed(layout.sizeBytes, layout.alignBytes)
    try {
        return layout.readNative(addr)
    } finally {
        kmDealloc(addr, layout.sizeBytes, layout.alignBytes)
    }
}
