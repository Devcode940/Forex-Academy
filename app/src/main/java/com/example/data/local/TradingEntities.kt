package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trading_account")
data class TradingAccountEntity(
    @PrimaryKey val id: Int = 1,
    val balance: Double,
    val usedStake: Double,
    val unrealizedPnl: Double,
    val realizedPnl: Double,
    val totalTrades: Int,
    val winningTrades: Int
)

@Entity(tableName = "trading_positions")
data class TradingPositionEntity(
    @PrimaryKey val id: String,
    val pairSymbol: String,
    val direction: String,
    val stakeUsd: Double,
    val leverage: Int,
    val entryPrice: Double,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val currentPrice: Double,
    val openedAtLabel: String,
    val createdAt: Long
)

@Entity(tableName = "trading_pending_orders")
data class TradingPendingOrderEntity(
    @PrimaryKey val id: String,
    val pairSymbol: String,
    val direction: String,
    val orderType: String,
    val targetPrice: Double,
    val stakeUsd: Double,
    val leverage: Int,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val createdAtLabel: String,
    val createdAt: Long
)

@Entity(tableName = "trading_closed_trades")
data class TradingClosedTradeEntity(
    @PrimaryKey val id: String,
    val pairSymbol: String,
    val direction: String,
    val stakeUsd: Double,
    val leverage: Int,
    val entryPrice: Double,
    val exitPrice: Double,
    val realizedPnl: Double,
    val pipsPnl: Double,
    val closeReason: String,
    val closedAtLabel: String,
    val closedAt: Long
)

@Entity(tableName = "trading_settings")
data class TradingSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val selectedPairSymbol: String,
    val selectedTimeframe: String,
    val isMarketLive: Boolean,
    val simulationSpeed: Int,
    val activeIndicatorsJson: String
)
