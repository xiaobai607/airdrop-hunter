package com.airdrophunter.app.data

/**
 * Periodic on-chain fee capture: transactions the saved wallet itself paid
 * for become pending bills for the user to attribute to a project.
 * Dedup is by the stable pending-bill id (chain + address + tx hash) plus
 * the recorded-transaction check, so re-syncs never duplicate a fee.
 */
object WalletFeeAutoAccountingPolicy {
    const val LOOKBACK_MILLIS = 30L * 24 * 60 * 60 * 1000
    const val MAX_BILLS_PER_SYNC = 50

    fun eligible(
        transactions: List<WalletTransactionDto>,
        nowMillis: Long
    ): List<WalletTransactionDto> = transactions
        .filter { tx ->
            tx.fee_paid_by_wallet &&
                !tx.status.equals("pending", ignoreCase = true) &&
                tx.hash.isNotBlank() &&
                tx.timestamp > 0 &&
                tx.timestamp * 1000L >= nowMillis - LOOKBACK_MILLIS &&
                tx.timestamp * 1000L <= nowMillis + 24L * 60 * 60 * 1000 &&
                (tx.gas_cost_native.toDoubleOrNull() ?: 0.0) > 0.0
        }
        .sortedByDescending { it.timestamp }
        .take(MAX_BILLS_PER_SYNC)

    fun pendingBill(wallet: WalletDto, tx: WalletTransactionDto): PendingBillEntity {
        val suggestedGas = WalletTransactionAccountingPolicy.suggestedGasCostUsd(tx)
            .toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return PendingBillEntity(
            id = WalletTransactionIdentity.pendingBillId(tx.chain, wallet.address, tx.hash, wallet.ecosystem),
            txHash = tx.hash,
            walletAddress = wallet.address,
            gasCostUsd = suggestedGas,
            interactionMethod = "链上交易导入",
            timestamp = tx.timestamp * 1000L,
            chain = tx.chain,
            network = tx.chain,
            assetBreakdownJson = LedgerAssetBreakdownCodec.encode(
                listOfNotNull(
                    tx.gas_cost_native.takeIf { it.isNotBlank() && tx.native_symbol.isNotBlank() }?.let {
                        LedgerAssetAmount(
                            kind = "gas",
                            amount_native = it,
                            symbol = tx.native_symbol,
                            decimals = WalletTransactionAccountingPolicy.nativeDecimals(tx),
                            usd_valuation = tx.gas_cost_usd?.toDoubleOrNull(),
                            valuation_timestamp = tx.native_price_timestamp,
                            valuation_source = tx.native_price_source
                        )
                    }
                )
            )
        )
    }
}
