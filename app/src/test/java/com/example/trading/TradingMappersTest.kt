package com.example.trading

import com.example.data.local.TradingPositionEntity
import com.example.data.local.TradingSettings
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TradingMappersTest {

    @Test
    fun accountRoundTrip_preservesValues() {
        val account = TradingAccountState(
            balance = 12500.5,
            usedStake = 200.0,
            unrealizedPnl = -15.25,
            realizedPnl = 300.0,
            totalTrades = 12,
            winningTrades = 7
        )

        val restored = account.toEntity().toDomain()

        assertEquals(account.balance, restored.balance, 0.0001)
        assertEquals(account.usedStake, restored.usedStake, 0.0001)
        assertEquals(account.unrealizedPnl, restored.unrealizedPnl, 0.0001)
        assertEquals(account.realizedPnl, restored.realizedPnl, 0.0001)
        assertEquals(account.totalTrades, restored.totalTrades)
        assertEquals(account.winningTrades, restored.winningTrades)
    }

    @Test
    fun positionRoundTrip_preservesValues() {
        val position = VirtualPosition(
            id = "pos_1",
            pair = ForexPair.GBP_USD,
            direction = TradeDirection.BUY,
            stakeUsd = 50.0,
            leverage = 20,
            entryPrice = 1.27,
            stopLoss = 1.26,
            takeProfit = 1.29,
            currentPrice = 1.275,
            openedAtLabel = "10:00:00"
        )

        val restored = position.toEntity(createdAt = 123L).toDomain()

        assertNotNull(restored)
        restored!!
        assertEquals(position.id, restored.id)
        assertEquals(position.pair, restored.pair)
        assertEquals(position.direction, restored.direction)
        assertEquals(position.stakeUsd, restored.stakeUsd, 0.0001)
        assertEquals(position.leverage, restored.leverage)
        assertEquals(position.entryPrice, restored.entryPrice, 0.0001)
        assertEquals(position.stopLoss, restored.stopLoss)
        assertEquals(position.takeProfit, restored.takeProfit)
    }

    @Test
    fun settingsRoundTrip_preservesValues() {
        val settings = TradingSettings(
            selectedPair = ForexPair.XAU_USD,
            selectedTimeframe = Timeframe.H1,
            isMarketLive = false,
            simulationSpeed = 5,
            activeIndicators = setOf(ChartIndicator.RSI_14, ChartIndicator.MACD)
        )

        val restored = settings.toEntity().toDomain()

        assertEquals(settings.selectedPair, restored.selectedPair)
        assertEquals(settings.selectedTimeframe, restored.selectedTimeframe)
        assertEquals(settings.isMarketLive, restored.isMarketLive)
        assertEquals(settings.simulationSpeed, restored.simulationSpeed)
        assertEquals(settings.activeIndicators, restored.activeIndicators)
    }

    @Test
    fun invalidPairReturnsNullPosition() {
        val entity = TradingPositionEntity(
            id = "x",
            pairSymbol = "NOPE/USD",
            direction = "BUY",
            stakeUsd = 10.0,
            leverage = 10,
            entryPrice = 1.0,
            stopLoss = null,
            takeProfit = null,
            currentPrice = 1.0,
            openedAtLabel = "now",
            createdAt = 1L
        )

        assertNull(entity.toDomain())
    }
}
