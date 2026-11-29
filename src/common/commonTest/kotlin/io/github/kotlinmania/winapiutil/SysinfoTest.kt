// port-lint: tests sysinfo.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SysinfoTest {
    @Test
    fun computerNameKindHasAllVariants() {
        assertEquals(8, ComputerNameKind.entries.size)
    }

    @Test
    fun computerNameKindVariantsMatchUpstream() {
        val expected =
            listOf(
                ComputerNameKind.DnsDomain,
                ComputerNameKind.DnsFullyQualified,
                ComputerNameKind.DnsHostname,
                ComputerNameKind.NetBios,
                ComputerNameKind.PhysicalDnsDomain,
                ComputerNameKind.PhysicalDnsFullyQualified,
                ComputerNameKind.PhysicalDnsHostname,
                ComputerNameKind.PhysicalNetBios,
            )
        assertEquals(expected, ComputerNameKind.entries)
    }

    @Test
    fun computerNameKindToFormatMatchesWin32Values() {
        assertEquals(0, ComputerNameKind.NetBios.toFormat())
        assertEquals(1, ComputerNameKind.DnsHostname.toFormat())
        assertEquals(2, ComputerNameKind.DnsDomain.toFormat())
        assertEquals(3, ComputerNameKind.DnsFullyQualified.toFormat())
        assertEquals(4, ComputerNameKind.PhysicalNetBios.toFormat())
        assertEquals(5, ComputerNameKind.PhysicalDnsHostname.toFormat())
        assertEquals(6, ComputerNameKind.PhysicalDnsDomain.toFormat())
        assertEquals(7, ComputerNameKind.PhysicalDnsFullyQualified.toFormat())
    }

    @OptIn(ExperimentalUnsignedTypes::class)
    @Test
    fun checkedComputerNameBufferValidationUsesRustTryFrom() {
        val okLen = checkedComputerNameAllocLength(16u)
        assertTrue(okLen is Result.Ok)
        assertEquals(16, okLen.okValue())

        val overflowLen = checkedComputerNameAllocLength(UInt.MAX_VALUE)
        assertTrue(overflowLen is Result.Err)
        assertEquals("GetComputerNameExW buffer length overflowed usize", overflowLen.errValue())

        val wideHost = ushortArrayOf('H'.code.toUShort(), 'O'.code.toUShort(), 'S'.code.toUShort(), 'T'.code.toUShort(), 0u)
        val decoded = decodeComputerNameWideBuffer(len1 = 5u, len2 = 4u, buf = wideHost)
        assertTrue(decoded is Result.Ok)
        assertEquals("HOST", decoded.okValue())

        val mismatch = decodeComputerNameWideBuffer(len1 = 4u, len2 = 4u, buf = wideHost)
        assertTrue(mismatch is Result.Err)
        assertTrue(mismatch.errValue().contains("expected length strictly less than 4 but got 4"))
    }

    @Test
    fun itworks() {
        val kinds =
            listOf(
                ComputerNameKind.DnsDomain,
                ComputerNameKind.DnsFullyQualified,
                ComputerNameKind.DnsHostname,
                ComputerNameKind.NetBios,
                ComputerNameKind.PhysicalDnsDomain,
                ComputerNameKind.PhysicalDnsFullyQualified,
                ComputerNameKind.PhysicalDnsHostname,
                ComputerNameKind.PhysicalNetBios,
            )
        for (kind in kinds) {
            try {
                val name = getComputerName(kind)
                println("$kind: $name")
            } catch (_: UnsupportedOperationException) {
                // Expected on non-Windows host platforms
            }
        }
    }
}
