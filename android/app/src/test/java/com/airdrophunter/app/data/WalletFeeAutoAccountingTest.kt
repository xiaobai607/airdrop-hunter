package com.airdrophunter.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletFeeAutoAccountingTest {
    private fun tx(
        hash: String,
        ageDays: Long,
        feePaid: Boolean = true,
        status: String = "success",
        gasNative: String = "0.001"
    ) = WalletTransactionDto(
        chain = "ethereum", hash = hash,
        timestamp = NOW / 1000 - ageDays * 24 * 3600,
        from_address = "0xabc", to_address = "0xdef",
        total_fee_base_unit = "1000", fee_type = "evm_gas_wei",
        gas_cost_native = gasNative, native_symbol = "ETH",
        gas_cost_usd = "2.50", fee_paid_by_wallet = feePaid, status = status
    )

    @Test
    fun eligibleKeepsOnlyRecentConfirmedSelfPaidFees() {
        val rows = listOf(
            tx("0x1", 1),
            tx("0x2", 40),
            tx("0x3", 1, feePaid = false),
            tx("0x4", 1, status = "pending"),
            tx("0x5", 1, gasNative = "0")
        )
        assertEquals(listOf("0x1"), WalletFeeAutoAccountingPolicy.eligible(rows, NOW).map { it.hash })
    }

    @Test
    fun pendingBillIdIsStableForDedup() {
        val wallet = WalletDto(
            id = "w1", wallet_name = "Main", chain = "Ethereum", network_icon = "",
            address = "0xAbC0000000000000000000000000000000000000"
        )
        val a = WalletFeeAutoAccountingPolicy.pendingBill(wallet, tx("0xABC", 1))
        val b = WalletFeeAutoAccountingPolicy.pendingBill(wallet, tx("0xabc", 1))
        assertEquals(a.id, b.id)
        assertEquals(2.50, a.gasCostUsd, 0.001)
        assertTrue(a.assetBreakdownJson.orEmpty().contains("ETH"))
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
