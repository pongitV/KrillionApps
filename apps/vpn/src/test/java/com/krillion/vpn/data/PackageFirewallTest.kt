package com.krillion.vpn.data

import org.junit.Assert.*
import org.junit.Test

class PackageFirewallTest {
    private val pkg = "com.example.app"

    @Test fun identifiesAvailableCommandsWithoutChangingAnyRule() {
        assertFalse(ConnectivityCommands.probe.contains("set-"))
        assertTrue(ConnectivityCommands.supported("chain:disabled"))
        assertTrue(ConnectivityCommands.supported("set-chain3-enabled true\nset-package-networking-enabled false"))
        assertFalse(ConnectivityCommands.supported("Unknown command: get-chain3-enabled"))
    }

    @Test fun blockingAndReleasingOnePackageNeverTurnsOffTheSharedChain() {
        val block = ConnectivityCommands.change(pkg, true)
        assertTrue(block.startsWith("cmd connectivity set-chain3-enabled true"))
        assertTrue(block.contains("set-package-networking-enabled false $pkg"))
        val unblock = ConnectivityCommands.change(pkg, false)
        assertTrue(unblock.contains("set-package-networking-enabled true $pkg"))
        assertFalse(unblock.contains("set-chain3-enabled"))
        assertFalse(block.contains("set-chain3-enabled false"))
    }

    @Test fun packageReadbackWinsOverWriteMessage() {
        val write = "Disabled networking for $pkg, appId 10020"
        assertTrue(ConnectivityCommands.confirmed(pkg, true, write))
        assertTrue(ConnectivityCommands.confirmed(pkg, false, "$pkg:allow"))
        assertFalse(ConnectivityCommands.confirmed(pkg, true, "$write\n$pkg:allow"))
        assertFalse(ConnectivityCommands.confirmed(pkg, true, "$pkg:deny\nchain:disabled"))
        assertFalse(ConnectivityCommands.confirmed(pkg, false, "Enabled networking for $pkg.other, appId 10021"))
        assertFalse(ConnectivityCommands.confirmed(pkg, true, "Permission denied"))
    }

    @Test fun invalidPackageNamesNeverReachTheShell() {
        for (value in listOf("com.example;id", "a.b\nx", "not valid", "-a.b", "a/b", "")) {
            assertTrue(runCatching { ConnectivityCommands.change(value, true) }.isFailure)
        }
    }
}
