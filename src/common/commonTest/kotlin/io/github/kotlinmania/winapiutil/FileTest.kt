// port-lint: tests file.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.windowssys.windows.win32.foundation.FILETIME
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.BY_HANDLE_FILE_INFORMATION
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileTest {
    @Test
    fun isHiddenReturnsTrueWhenHiddenBitSet() {
        assertTrue(isHidden(FILE_ATTRIBUTE_HIDDEN))
    }

    @Test
    fun isHiddenReturnsFalseWhenHiddenBitNotSet() {
        assertFalse(isHidden(0uL))
        assertFalse(isHidden(1uL))
        assertFalse(isHidden(0xFFFFFFFDuL))
    }

    @Test
    fun isHiddenReturnsTrueWhenHiddenBitAmongOthers() {
        assertTrue(isHidden(FILE_ATTRIBUTE_HIDDEN or 0x80uL))
    }

    @Test
    fun filetimeToU64ReturnsNullForZero() {
        val ft = FILETIME(dwLowDateTime = 0u, dwHighDateTime = 0u)
        assertNull(filetimeToU64(ft))
    }

    @Test
    fun filetimeToU64CombinesHighAndLow() {
        val ft = FILETIME(dwLowDateTime = 0x12345678u, dwHighDateTime = 0x9ABCDEF0u)
        val expected = (0x9ABCDEF0uL shl 32) or 0x12345678uL
        assertEquals(expected, filetimeToU64(ft))
    }

    @Test
    fun fileSizeCombinesHighAndLow() {
        val info =
            Information(
                fileAttributesValue = 0u,
                creationTime = FILETIME(),
                lastAccessTime = FILETIME(),
                lastWriteTime = FILETIME(),
                volumeSerialNumberValue = 0u,
                fileSizeHigh = 0x00000001u,
                fileSizeLow = 0x00000002u,
                numberOfLinksValue = 1u,
                fileIndexHigh = 0u,
                fileIndexLow = 0u,
            )
        assertEquals((1uL shl 32) or 2uL, info.fileSize())
    }

    @Test
    fun fileIndexCombinesHighAndLow() {
        val info =
            Information(
                fileAttributesValue = 0u,
                creationTime = FILETIME(),
                lastAccessTime = FILETIME(),
                lastWriteTime = FILETIME(),
                volumeSerialNumberValue = 0u,
                fileSizeHigh = 0u,
                fileSizeLow = 0u,
                numberOfLinksValue = 1u,
                fileIndexHigh = 0xABCDu,
                fileIndexLow = 0x1234u,
            )
        assertEquals((0xABCDuL shl 32) or 0x1234uL, info.fileIndex())
    }

    @Test
    fun typeIsCharReturnsTrueForCharType() {
        assertEquals(true, FileType(FILE_TYPE_CHAR).isChar())
        assertEquals(false, FileType(FILE_TYPE_CHAR).isDisk())
    }

    @Test
    fun typeIsDiskReturnsTrueForDiskType() {
        assertEquals(true, FileType(FILE_TYPE_DISK).isDisk())
        assertEquals(false, FileType(FILE_TYPE_DISK).isPipe())
    }

    @Test
    fun typeIsPipeReturnsTrueForPipeType() {
        assertEquals(true, FileType(FILE_TYPE_PIPE).isPipe())
        assertEquals(false, FileType(FILE_TYPE_PIPE).isUnknown())
    }

    @Test
    fun typeIsUnknownReturnsTrueForUnknownType() {
        assertEquals(true, FileType(FILE_TYPE_UNKNOWN).isUnknown())
        assertEquals(false, FileType(FILE_TYPE_UNKNOWN).isChar())
    }

    @Test
    fun informationAccessorsAndZeroedLayoutRoundTrip() {
        val zeroed = zeroedByHandleFileInformation()
        assertEquals(0u, zeroed.dwFileAttributes)
        assertNull(Information(zeroed).creationTime())

        val raw =
            BY_HANDLE_FILE_INFORMATION(
                dwFileAttributes = FILE_ATTRIBUTE_HIDDEN.toUInt(),
                ftCreationTime = FILETIME(dwLowDateTime = 1u, dwHighDateTime = 2u),
                ftLastAccessTime = FILETIME(dwLowDateTime = 3u, dwHighDateTime = 4u),
                ftLastWriteTime = FILETIME(dwLowDateTime = 0u, dwHighDateTime = 0u),
                dwVolumeSerialNumber = 0xCAFEBABEu,
                nFileSizeHigh = 0u,
                nFileSizeLow = 512u,
                nNumberOfLinks = 3u,
                nFileIndexHigh = 0u,
                nFileIndexLow = 7u,
            )
        val layout = byHandleFileInformationTypeLayout()
        val buf = ByteArray(layout.sizeBytes.toInt())
        layout.writeBytes(buf, 0, raw)
        val decodedRaw = layout.readBytes(buf, 0)
        val info = Information(decodedRaw).clone()

        assertEquals(FILE_ATTRIBUTE_HIDDEN, info.fileAttributes())
        assertTrue(info.isHidden())
        assertEquals((2uL shl 32) or 1uL, info.creationTime())
        assertEquals((4uL shl 32) or 3uL, info.lastAccessTime())
        assertNull(info.lastWriteTime())
        assertEquals(0xCAFEBABEuL, info.volumeSerialNumber())
        assertEquals(512uL, info.fileSize())
        assertEquals(3uL, info.numberOfLinks())
        assertEquals(7uL, info.fileIndex())

        val ftLayout = fileTypeLayout()
        val ftBuf = ByteArray(ftLayout.sizeBytes.toInt())
        ftLayout.writeBytes(ftBuf, 0, FileType(FILE_TYPE_DISK).clone())
        assertTrue(ftLayout.readBytes(ftBuf, 0).isDisk())
    }
}
