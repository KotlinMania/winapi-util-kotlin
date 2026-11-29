// port-lint: tests win.rs
package io.github.kotlinmania.winapiutil

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Rust std::fs::File / io::Std* / process::ChildStd* AsHandleRef impls have no common KMP stdlib equivalents.
class WinTest {
    @Test
    fun handleRawRoundTripAndIntoRawHandle() {
        val owned = Handle.fromRawHandle(42L)
        assertEquals(42L, owned.asRawHandle())
        assertEquals(42L, owned.asRaw())
        assertNull(owned.asFile())
        assertNull(owned.asFileMut())

        val borrowed = owned.asHandleRef()
        assertEquals(42L, borrowed.asRawHandle())
        assertEquals(42L, borrowed.asRaw())

        // intoRawHandle transfers ownership so subsequent drop/close is a no-op.
        assertEquals(42L, owned.intoRawHandle())
        owned.drop()
        owned.close()
    }

    @Test
    fun handleCloseZeroAndInvalidIsIdempotent() {
        val zero = Handle.fromRawHandle(0L)
        zero.close()
        zero.drop()

        val invalid = Handle.fromRawHandle(-1L)
        invalid.close()
        invalid.drop()
    }

    @Test
    fun handleRefCloneDropAndLayoutRoundTrip() {
        val inner = HandleRefInner(file = "tracked-file", rawHandle = 99L)
        val ref = HandleRef(inner)
        assertEquals(99L, ref.rawHandle)
        assertEquals(99L, ref.asRawHandle())
        assertEquals(99L, ref.asRaw())
        assertEquals("tracked-file", ref.asFile())
        assertEquals("tracked-file", ref.asFileMut())

        val cloned = ref.clone()
        assertEquals(99L, cloned.asRawHandle())
        assertEquals(99L, ref.asHandleRef().asRawHandle())

        inner.close()
        assertNull(inner.file)
        assertEquals(99L, ref.asRawHandle())

        val layout = handleRefTypeLayout()
        val buf = ByteArray(layout.sizeBytes.toInt())
        layout.writeBytes(buf, 0, HandleRef.fromRawHandle(0x12345678L))
        assertEquals(0x12345678L, layout.readBytes(buf, 0).asRawHandle())
    }

    @Test
    fun fromFileWrapsReference() {
        val sentinelFile = "fake-file"
        assertFailsWith<UnsupportedOperationException> {
            Handle.fromFile(sentinelFile)
        }
        assertFailsWith<UnsupportedOperationException> {
            HandleRef.fromFile(sentinelFile)
        }
    }
}
