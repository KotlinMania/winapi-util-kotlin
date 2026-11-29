// port-lint: source sysinfo.rs
package io.github.kotlinmania.winapiutil

import io.github.kotlinmania.rustlang.core.convert.num.tryFrom
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.COMPUTER_NAME_FORMAT
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNameDnsDomain
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNameDnsFullyQualified
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNameDnsHostname
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNameNetBIOS
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNamePhysicalDnsDomain
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNamePhysicalDnsFullyQualified
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNamePhysicalDnsHostname
import io.github.kotlinmania.windowssys.windows.win32.system.systeminformation.ComputerNamePhysicalNetBIOS

/**
 * The type of name to be retrieved by [getComputerName].
 */
public enum class ComputerNameKind {
    /**
     * The name of the DNS domain assigned to the local computer. If the local
     * computer is a node in a cluster, lpBuffer receives the DNS domain name
     * of the cluster virtual server.
     */
    DnsDomain,

    /**
     * The fully qualified DNS name that uniquely identifies the local
     * computer. This name is a combination of the DNS host name and the DNS
     * domain name, using the form HostName.DomainName. If the local computer
     * is a node in a cluster, lpBuffer receives the fully qualified DNS name
     * of the cluster virtual server.
     */
    DnsFullyQualified,

    /**
     * The DNS host name of the local computer. If the local computer is a
     * node in a cluster, lpBuffer receives the DNS host name of the cluster
     * virtual server.
     */
    DnsHostname,

    /**
     * The NetBIOS name of the local computer. If the local computer is a node
     * in a cluster, lpBuffer receives the NetBIOS name of the cluster virtual
     * server.
     */
    NetBios,

    /**
     * The name of the DNS domain assigned to the local computer. If the local
     * computer is a node in a cluster, lpBuffer receives the DNS domain name
     * of the local computer, not the name of the cluster virtual server.
     */
    PhysicalDnsDomain,

    /**
     * The fully qualified DNS name that uniquely identifies the computer. If
     * the local computer is a node in a cluster, lpBuffer receives the fully
     * qualified DNS name of the local computer, not the name of the cluster
     * virtual server.
     *
     * The fully qualified DNS name is a combination of the DNS host name and
     * the DNS domain name, using the form HostName.DomainName.
     */
    PhysicalDnsFullyQualified,

    /**
     * The DNS host name of the local computer. If the local computer is a
     * node in a cluster, lpBuffer receives the DNS host name of the local
     * computer, not the name of the cluster virtual server.
     */
    PhysicalDnsHostname,

    /**
     * The NetBIOS name of the local computer. If the local computer is a node
     * in a cluster, lpBuffer receives the NetBIOS name of the local computer,
     * not the name of the cluster virtual server.
     */
    PhysicalNetBios,
    ;

    public fun toFormat(): COMPUTER_NAME_FORMAT =
        when (this) {
            DnsDomain -> ComputerNameDnsDomain
            DnsFullyQualified -> ComputerNameDnsFullyQualified
            DnsHostname -> ComputerNameDnsHostname
            NetBios -> ComputerNameNetBIOS
            PhysicalDnsDomain -> ComputerNamePhysicalDnsDomain
            PhysicalDnsFullyQualified -> ComputerNamePhysicalDnsFullyQualified
            PhysicalDnsHostname -> ComputerNamePhysicalDnsHostname
            PhysicalNetBios -> ComputerNamePhysicalNetBIOS
        }
}

internal const val COMPUTER_NAME_NET_BIOS: COMPUTER_NAME_FORMAT = ComputerNameNetBIOS
internal const val COMPUTER_NAME_DNS_HOSTNAME: COMPUTER_NAME_FORMAT = ComputerNameDnsHostname
internal const val COMPUTER_NAME_DNS_DOMAIN: COMPUTER_NAME_FORMAT = ComputerNameDnsDomain
internal const val COMPUTER_NAME_DNS_FULLY_QUALIFIED: COMPUTER_NAME_FORMAT = ComputerNameDnsFullyQualified
internal const val COMPUTER_NAME_PHYSICAL_NET_BIOS: COMPUTER_NAME_FORMAT = ComputerNamePhysicalNetBIOS
internal const val COMPUTER_NAME_PHYSICAL_DNS_HOSTNAME: COMPUTER_NAME_FORMAT = ComputerNamePhysicalDnsHostname
internal const val COMPUTER_NAME_PHYSICAL_DNS_DOMAIN: COMPUTER_NAME_FORMAT = ComputerNamePhysicalDnsDomain
internal const val COMPUTER_NAME_PHYSICAL_DNS_FULLY_QUALIFIED: COMPUTER_NAME_FORMAT =
    ComputerNamePhysicalDnsFullyQualified

/**
 * Retrieves a NetBIOS or DNS name associated with the local computer.
 *
 * The names are established at system startup, when the system reads them
 * from the registry.
 *
 * This corresponds to calling `GetComputerNameExW`.
 */
public fun getComputerName(kind: ComputerNameKind): String = getComputerNamePlatform(kind)

internal expect fun getComputerNamePlatform(kind: ComputerNameKind): String

internal fun checkedComputerNameAllocLength(len1: UInt): Result<Int, String> =
    when (val converted = Int.tryFrom(len1)) {
        is Result.Ok<Int, *> -> Result.Ok(converted.okValue())
        is Result.Err<*, *> ->
            Result.Err("GetComputerNameExW buffer length overflowed usize")
    }

@OptIn(ExperimentalUnsignedTypes::class)
internal fun decodeComputerNameWideBuffer(
    len1: UInt,
    len2: UInt,
    buf: UShortArray,
): Result<String, String> {
    if (len1 <= len2) {
        val msg =
            "GetComputerNameExW buffer length mismatch, " +
                "expected length strictly less than $len1 but got $len2"
        return Result.Err(msg)
    }
    val len = Int.tryFrom(len2).expect("len1 fits implies len2 fits")
    val chars = CharArray(len) { idx -> Char(buf[idx].toInt()) }
    return Result.Ok(chars.concatToString())
}
