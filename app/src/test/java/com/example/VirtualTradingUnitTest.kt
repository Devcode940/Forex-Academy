package com.example

import com.example.trading.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VirtualTradingUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testIndicatorCalculationsProduceValidValues() {
        val candles = MarketDataEngine.generateInitialCandles(ForexPair.EUR_USD, Timeframe.M15, count = 80)
        assertEquals(80, candles.size)

        val ema20 = IndicatorCalculator.calculateEma(candles, 20)
        assertNull(ema20[18])
        assertNotNull(ema20[19])
        assertNotNull(ema20.last())

        val bb = IndicatorCalculator.calculateBollingerBands(candles, 20, 2.0)
        assertNotNull(bb.upper.last())
        assertNotNull(bb.middle.last())
        assertNotNull(bb.lower.last())
        assertTrue(bb.upper.last()!! > bb.middle.last()!!)
        assertTrue(bb.middle.last()!! > bb.lower.last()!!)

        val rsi = IndicatorCalculator.calculateRsi(candles, 14)
        val lastRsi = rsi.last()
        assertNotNull(lastRsi)
        assertTrue(lastRsi!! in 0.0..100.0)

        val macd = IndicatorCalculator.calculateMacd(candles)
        assertNotNull(macd.macdLine.last())
        assertNotNull(macd.signalLine.last())
        assertNotNull(macd.histogram.last())
    }

    @Test
    fun testOrderExecutionStakeValidationAndClosing() {
        val vm = VirtualTradingViewModel()
        val initialState = vm.uiState.value
        assertEquals(10000.0, initialState.account.balance, 0.01)
        assertTrue(initialState.candles.isNotEmpty())

        // Reject stake below $10
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.MARKET,
            stakeUsd = 5.0,
            leverage = 50,
            targetPrice = null,
            stopLoss = null,
            takeProfit = null
        )
        assertTrue(vm.uiState.value.openPositions.isEmpty())

        // Accept $50 stake
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.MARKET,
            stakeUsd = 50.0,
            leverage = 50,
            targetPrice = null,
            stopLoss = null,
            takeProfit = null
        )
        assertEquals(1, vm.uiState.value.openPositions.size)
        assertEquals(50.0, vm.uiState.value.account.usedStake, 0.01)

        // Close position and verify trade history updated
        val posId = vm.uiState.value.openPositions.first().id
        vm.closePosition(posId)
        assertTrue(vm.uiState.value.openPositions.isEmpty())
        assertEquals(0.0, vm.uiState.value.account.usedStake, 0.01)
        assertEquals(1, vm.uiState.value.tradeHistory.size)
        assertEquals(CloseReason.MANUAL, vm.uiState.value.tradeHistory.first().closeReason)
    }

    @Test
    fun testDrawingToolsAddAndClear() {
        val vm = VirtualTradingViewModel()
        vm.selectDrawingTool(DrawingTool.TREND_LINE)
        vm.onChartTap(10, 1.0840)
        assertNotNull(vm.uiState.value.pendingDrawAnchor)
        vm.onChartTap(25, 1.0870)
        assertNull(vm.uiState.value.pendingDrawAnchor)
        assertEquals(1, vm.uiState.value.currentDrawings.size)

        vm.selectDrawingTool(DrawingTool.FIB_RETRACEMENT)
        vm.onChartTap(15, 1.0830)
        vm.onChartTap(30, 1.0890)
        assertEquals(2, vm.uiState.value.currentDrawings.size)

        vm.undoLastDrawing()
        assertEquals(1, vm.uiState.value.currentDrawings.size)
        vm.clearDrawings()
        assertTrue(vm.uiState.value.currentDrawings.isEmpty())
    }

    @Test
    fun testModifyPositionSlTpValidatesDirection() {
        val vm = VirtualTradingViewModel()
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.MARKET,
            stakeUsd = 50.0,
            leverage = 50,
            targetPrice = null,
            stopLoss = null,
            takeProfit = null
        )
        val pos = vm.uiState.value.openPositions.first()
        val entry = pos.entryPrice

        // Invalid: SL above entry for BUY
        vm.modifyPositionSlTp(pos.id, newSl = entry + 0.01, newTp = null)
        assertNull(vm.uiState.value.openPositions.first().stopLoss)

        // Invalid: TP below entry for BUY
        vm.modifyPositionSlTp(pos.id, newSl = null, newTp = entry - 0.01)
        assertNull(vm.uiState.value.openPositions.first().takeProfit)

        // Invalid: NaN
        vm.modifyPositionSlTp(pos.id, newSl = Double.NaN, newTp = null)
        assertNull(vm.uiState.value.openPositions.first().stopLoss)

        // Valid SL/TP for BUY
        val validSl = entry - (pos.pair.pipSize * 20)
        val validTp = entry + (pos.pair.pipSize * 40)
        vm.modifyPositionSlTp(pos.id, newSl = validSl, newTp = validTp)
        val updated = vm.uiState.value.openPositions.first()
        assertEquals(validSl, updated.stopLoss!!, 0.0000001)
        assertEquals(validTp, updated.takeProfit!!, 0.0000001)
    }

    @Test
    fun testPlaceOrderRejectsInvalidTargetsAndRiskLevels() {
        val vm = VirtualTradingViewModel()
        val quote = vm.uiState.value.currentQuote!!
        val ask = quote.ask

        // Invalid SL side for BUY market order
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.MARKET,
            stakeUsd = 25.0,
            leverage = 20,
            targetPrice = null,
            stopLoss = ask + 0.01,
            takeProfit = null
        )
        assertTrue(vm.uiState.value.openPositions.isEmpty())

        // Invalid TP side for SELL market order
        val bid = quote.bid
        vm.placeOrder(
            direction = TradeDirection.SELL,
            orderType = OrderType.MARKET,
            stakeUsd = 25.0,
            leverage = 20,
            targetPrice = null,
            stopLoss = null,
            takeProfit = bid + 0.01
        )
        assertTrue(vm.uiState.value.openPositions.isEmpty())

        // Pending order requires a target price
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.LIMIT,
            stakeUsd = 25.0,
            leverage = 20,
            targetPrice = null,
            stopLoss = null,
            takeProfit = null
        )
        assertTrue(vm.uiState.value.pendingOrders.isEmpty())
    }

    @Test
    fun testResetAccountClearsTradingState() {
        val vm = VirtualTradingViewModel()
        vm.placeOrder(
            direction = TradeDirection.BUY,
            orderType = OrderType.MARKET,
            stakeUsd = 50.0,
            leverage = 50,
            targetPrice = null,
            stopLoss = null,
            takeProfit = null
        )
        assertTrue(vm.uiState.value.openPositions.isNotEmpty())

        vm.resetAccount(startingBalance = 5000.0)
        val state = vm.uiState.value
        assertTrue(state.openPositions.isEmpty())
        assertTrue(state.pendingOrders.isEmpty())
        assertTrue(state.tradeHistory.isEmpty())
        assertEquals(5000.0, state.account.balance, 0.01)
        assertEquals(0.0, state.account.usedStake, 0.01)
    }
}
