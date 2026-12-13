package com.example.data.repository

import com.example.data.local.TradingDao
import com.example.data.local.TradingSettings
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.trading.ClosedTrade
import com.example.trading.PendingOrder
import com.example.trading.TradingAccountState
import com.example.trading.VirtualPosition

class TradingDataRepository(private val dao: TradingDao) {

    suspend fun loadAccount(): TradingAccountState? = dao.getAccount()?.toDomain()

    suspend fun loadPositions(): List<VirtualPosition> = dao.getPositions().mapNotNull { it.toDomain() }

    suspend fun loadPendingOrders(): List<PendingOrder> = dao.getPendingOrders().mapNotNull { it.toDomain() }

    suspend fun loadClosedTrades(limit: Int = 200): List<ClosedTrade> =
        dao.getClosedTrades(limit).mapNotNull { it.toDomain() }

    suspend fun loadSettings(): TradingSettings? = dao.getSettings()?.toDomain()

    suspend fun persistSnapshot(
        account: TradingAccountState,
        positions: List<VirtualPosition>,
        pendingOrders: List<PendingOrder>,
        closedTrades: List<ClosedTrade>
    ) {
        val now = System.currentTimeMillis()
        dao.replaceTradingState(
            account = account.toEntity(),
            positions = positions.mapIndexed { index, p -> p.toEntity(createdAt = now - index) },
            pendingOrders = pendingOrders.mapIndexed { index, o -> o.toEntity(createdAt = now - index) },
            closedTrades = closedTrades.take(200).mapIndexed { index, t -> t.toEntity(closedAt = now - index) }
        )
    }

    suspend fun persistAccount(account: TradingAccountState) {
        dao.upsertAccount(account.toEntity())
    }

    suspend fun persistSettings(settings: TradingSettings) {
        dao.upsertSettings(settings.toEntity())
    }

    suspend fun reset(account: TradingAccountState = TradingAccountState(), settings: TradingSettings = TradingSettings()) {
        dao.resetTrading(account.toEntity(), settings.toEntity())
    }
}
