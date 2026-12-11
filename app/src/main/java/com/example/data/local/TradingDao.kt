package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TradingDao {

    @Query("SELECT * FROM trading_account WHERE id = 1 LIMIT 1")
    fun observeAccount(): Flow<TradingAccountEntity?>

    @Query("SELECT * FROM trading_account WHERE id = 1 LIMIT 1")
    suspend fun getAccount(): TradingAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: TradingAccountEntity)

    @Query("SELECT * FROM trading_positions ORDER BY createdAt DESC")
    fun observePositions(): Flow<List<TradingPositionEntity>>

    @Query("SELECT * FROM trading_positions ORDER BY createdAt DESC")
    suspend fun getPositions(): List<TradingPositionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosition(position: TradingPositionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPositions(positions: List<TradingPositionEntity>)

    @Query("DELETE FROM trading_positions WHERE id = :id")
    suspend fun deletePosition(id: String)

    @Query("DELETE FROM trading_positions")
    suspend fun clearPositions()

    @Query("SELECT * FROM trading_pending_orders ORDER BY createdAt DESC")
    fun observePendingOrders(): Flow<List<TradingPendingOrderEntity>>

    @Query("SELECT * FROM trading_pending_orders ORDER BY createdAt DESC")
    suspend fun getPendingOrders(): List<TradingPendingOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingOrder(order: TradingPendingOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingOrders(orders: List<TradingPendingOrderEntity>)

    @Query("DELETE FROM trading_pending_orders WHERE id = :id")
    suspend fun deletePendingOrder(id: String)

    @Query("DELETE FROM trading_pending_orders")
    suspend fun clearPendingOrders()

    @Query("SELECT * FROM trading_closed_trades ORDER BY closedAt DESC LIMIT :limit")
    fun observeClosedTrades(limit: Int = 200): Flow<List<TradingClosedTradeEntity>>

    @Query("SELECT * FROM trading_closed_trades ORDER BY closedAt DESC LIMIT :limit")
    suspend fun getClosedTrades(limit: Int = 200): List<TradingClosedTradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClosedTrade(trade: TradingClosedTradeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClosedTrades(trades: List<TradingClosedTradeEntity>)

    @Query("DELETE FROM trading_closed_trades")
    suspend fun clearClosedTrades()

    @Query("SELECT * FROM trading_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<TradingSettingsEntity?>

    @Query("SELECT * FROM trading_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): TradingSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: TradingSettingsEntity)

    @Transaction
    suspend fun replaceTradingState(
        account: TradingAccountEntity,
        positions: List<TradingPositionEntity>,
        pendingOrders: List<TradingPendingOrderEntity>,
        closedTrades: List<TradingClosedTradeEntity>
    ) {
        upsertAccount(account)
        clearPositions()
        upsertPositions(positions)
        clearPendingOrders()
        upsertPendingOrders(pendingOrders)
        clearClosedTrades()
        upsertClosedTrades(closedTrades)
    }

    @Transaction
    suspend fun resetTrading(account: TradingAccountEntity, settings: TradingSettingsEntity) {
        upsertAccount(account)
        clearPositions()
        clearPendingOrders()
        clearClosedTrades()
        upsertSettings(settings)
    }
}
