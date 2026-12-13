package com.example.data.local

import com.example.trading.ChartIndicator
import com.example.trading.ClosedTrade
import com.example.trading.CloseReason
import com.example.trading.ForexPair
import com.example.trading.OrderType
import com.example.trading.PendingOrder
import com.example.trading.Timeframe
import com.example.trading.TradeDirection
import com.example.trading.TradingAccountState
import com.example.trading.VirtualPosition
// No org.json dependency: indicators are stored as comma-separated enum names.

fun TradingAccountState.toEntity(): TradingAccountEntity = TradingAccountEntity(
    id = 1,
    balance = balance,
    usedStake = usedStake,
    unrealizedPnl = unrealizedPnl,
    realizedPnl = realizedPnl,
    totalTrades = totalTrades,
    winningTrades = winningTrades
)

fun TradingAccountEntity.toDomain(): TradingAccountState = TradingAccountState(
    balance = balance,
    usedStake = usedStake,
    unrealizedPnl = unrealizedPnl,
    realizedPnl = realizedPnl,
    totalTrades = totalTrades,
    winningTrades = winningTrades
)

fun VirtualPosition.toEntity(createdAt: Long = System.currentTimeMillis()): TradingPositionEntity =
    TradingPositionEntity(
        id = id,
        pairSymbol = pair.symbol,
        direction = direction.name,
        stakeUsd = stakeUsd,
        leverage = leverage,
        entryPrice = entryPrice,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        currentPrice = currentPrice,
        openedAtLabel = openedAtLabel,
        createdAt = createdAt
    )

fun TradingPositionEntity.toDomain(): VirtualPosition? {
    val pair = ForexPair.entries.firstOrNull { it.symbol == pairSymbol } ?: return null
    val dir = runCatching { TradeDirection.valueOf(direction) }.getOrNull() ?: return null
    return VirtualPosition(
        id = id,
        pair = pair,
        direction = dir,
        stakeUsd = stakeUsd,
        leverage = leverage,
        entryPrice = entryPrice,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        currentPrice = currentPrice,
        openedAtLabel = openedAtLabel
    )
}

fun PendingOrder.toEntity(createdAt: Long = System.currentTimeMillis()): TradingPendingOrderEntity =
    TradingPendingOrderEntity(
        id = id,
        pairSymbol = pair.symbol,
        direction = direction.name,
        orderType = orderType.name,
        targetPrice = targetPrice,
        stakeUsd = stakeUsd,
        leverage = leverage,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        createdAtLabel = createdAtLabel,
        createdAt = createdAt
    )

fun TradingPendingOrderEntity.toDomain(): PendingOrder? {
    val pair = ForexPair.entries.firstOrNull { it.symbol == pairSymbol } ?: return null
    val dir = runCatching { TradeDirection.valueOf(direction) }.getOrNull() ?: return null
    val type = runCatching { OrderType.valueOf(orderType) }.getOrNull() ?: return null
    return PendingOrder(
        id = id,
        pair = pair,
        direction = dir,
        orderType = type,
        targetPrice = targetPrice,
        stakeUsd = stakeUsd,
        leverage = leverage,
        stopLoss = stopLoss,
        takeProfit = takeProfit,
        createdAtLabel = createdAtLabel
    )
}

fun ClosedTrade.toEntity(closedAt: Long = System.currentTimeMillis()): TradingClosedTradeEntity =
    TradingClosedTradeEntity(
        id = id,
        pairSymbol = pair.symbol,
        direction = direction.name,
        stakeUsd = stakeUsd,
        leverage = leverage,
        entryPrice = entryPrice,
        exitPrice = exitPrice,
        realizedPnl = realizedPnl,
        pipsPnl = pipsPnl,
        closeReason = closeReason.name,
        closedAtLabel = closedAtLabel,
        closedAt = closedAt
    )

fun TradingClosedTradeEntity.toDomain(): ClosedTrade? {
    val pair = ForexPair.entries.firstOrNull { it.symbol == pairSymbol } ?: return null
    val dir = runCatching { TradeDirection.valueOf(direction) }.getOrNull() ?: return null
    val reason = runCatching { CloseReason.valueOf(closeReason) }.getOrNull() ?: return null
    return ClosedTrade(
        id = id,
        pair = pair,
        direction = dir,
        stakeUsd = stakeUsd,
        leverage = leverage,
        entryPrice = entryPrice,
        exitPrice = exitPrice,
        realizedPnl = realizedPnl,
        pipsPnl = pipsPnl,
        closeReason = reason,
        closedAtLabel = closedAtLabel
    )
}

data class TradingSettings(
    val selectedPair: ForexPair = ForexPair.EUR_USD,
    val selectedTimeframe: Timeframe = Timeframe.M15,
    val isMarketLive: Boolean = true,
    val simulationSpeed: Int = 1,
    val activeIndicators: Set<ChartIndicator> = setOf(ChartIndicator.EMA_20, ChartIndicator.VOLUME, ChartIndicator.RSI_14)
)

fun TradingSettings.toEntity(): TradingSettingsEntity = TradingSettingsEntity(
    id = 1,
    selectedPairSymbol = selectedPair.symbol,
    selectedTimeframe = selectedTimeframe.name,
    isMarketLive = isMarketLive,
    simulationSpeed = simulationSpeed,
    activeIndicatorsJson = activeIndicators.joinToString(",") { it.name }
)

fun TradingSettingsEntity.toDomain(): TradingSettings {
    val pair = ForexPair.entries.firstOrNull { it.symbol == selectedPairSymbol } ?: ForexPair.EUR_USD
    val tf = runCatching { Timeframe.valueOf(selectedTimeframe) }.getOrDefault(Timeframe.M15)
    val indicators = activeIndicatorsJson
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { name -> runCatching { ChartIndicator.valueOf(name) }.getOrNull() }
        .toSet()
    return TradingSettings(
        selectedPair = pair,
        selectedTimeframe = tf,
        isMarketLive = isMarketLive,
        simulationSpeed = simulationSpeed.coerceIn(1, 5),
        activeIndicators = indicators.ifEmpty { setOf(ChartIndicator.EMA_20, ChartIndicator.VOLUME, ChartIndicator.RSI_14) }
    )
}
