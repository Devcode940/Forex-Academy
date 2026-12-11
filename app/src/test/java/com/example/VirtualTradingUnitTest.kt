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
}
