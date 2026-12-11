package com.example.trading

import androidx.compose.ui.graphics.Color

enum class ForexPair(
    val symbol: String,
    val displayName: String,
    val basePrice: Double,
    val pipSize: Double,
    val decimals: Int,
    val spreadPips: Double,
    val volatilityFactor: Double
) {
    EUR_USD("EUR/USD", "Euro / US Dollar", 1.08540, 0.0001, 5, 1.2, 0.00045),
    GBP_USD("GBP/USD", "British Pound / US Dollar", 1.26820, 0.0001, 5, 1.5, 0.00055),
    USD_JPY("USD/JPY", "US Dollar / Japanese Yen", 153.420, 0.01, 3, 1.4, 0.065),
    XAU_USD("XAU/USD", "Gold / US Dollar", 2648.50, 0.1, 2, 2.8, 2.20),
    AUD_USD("AUD/USD", "Australian Dollar / US Dollar", 0.65480, 0.0001, 5, 1.4, 0.00040),
    USD_CAD("USD/CAD", "US Dollar / Canadian Dollar", 1.39250, 0.0001, 5, 1.6, 0.00045);

    fun formatPrice(price: Double): String = "%.${decimals}f".format(price)

    fun spreadPrice(): Double = spreadPips * pipSize
}

enum class Timeframe(val label: String, val minutes: Int, val volatilityScale: Double) {
    M1("1M", 1, 0.45),
    M5("5M", 5, 0.70),
    M15("15M", 15, 1.0),
    H1("1H", 60, 1.45),
    H4("4H", 240, 2.10),
    D1("1D", 1440, 3.20)
}

data class Candle(
    val index: Int,
    val timestampLabel: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Float
) {
    val isBullish: Boolean get() = close >= open
}

data class PairQuote(
    val pair: ForexPair,
    val bid: Double,
    val ask: Double,
    val openPrice: Double,
    val high24h: Double,
    val low24h: Double
) {
    val mid: Double get() = (bid + ask) / 2.0
    val changePercent: Double get() = if (openPrice != 0.0) ((mid - openPrice) / openPrice) * 100.0 else 0.0
    val spreadPips: Double get() = (ask - bid) / pair.pipSize
}

enum class ChartIndicator(val label: String) {
    EMA_20("EMA 20"),
    EMA_50("EMA 50"),
    BOLLINGER("BB (20,2)"),
    VOLUME("Volume"),
    RSI_14("RSI (14)"),
    MACD("MACD")
}

enum class DrawingTool(val label: String) {
    CURSOR("Crosshair"),
    HORIZONTAL_LINE("H-Line"),
    TREND_LINE("Trendline"),
    FIB_RETRACEMENT("Fib"),
    LONG_RULER("Long R:R"),
    SHORT_RULER("Short R:R")
}

sealed interface ChartDrawing {
    val id: String

    data class HorizontalLine(
        override val id: String,
        val price: Double,
        val color: Color,
        val label: String
    ) : ChartDrawing

    data class TrendLine(
        override val id: String,
        val startIndex: Int,
        val startPrice: Double,
        val endIndex: Int,
        val endPrice: Double
    ) : ChartDrawing

    data class FibRetracement(
        override val id: String,
        val startIndex: Int,
        val startPrice: Double,
        val endIndex: Int,
        val endPrice: Double
    ) : ChartDrawing

    data class PositionRuler(
        override val id: String,
        val isLong: Boolean,
        val entryIndex: Int,
        val entryPrice: Double,
        val stopLossPrice: Double,
        val takeProfitPrice: Double
    ) : ChartDrawing
}

enum class TradeDirection { BUY, SELL }

enum class OrderType(val label: String) {
    MARKET("Market"),
    LIMIT("Limit"),
    STOP("Stop")
}

data class VirtualPosition(
    val id: String,
    val pair: ForexPair,
    val direction: TradeDirection,
    val stakeUsd: Double,
    val leverage: Int,
    val entryPrice: Double,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val currentPrice: Double,
    val openedAtLabel: String
) {
    val notionalSize: Double get() = stakeUsd * leverage
    val priceDelta: Double
        get() = if (direction == TradeDirection.BUY) currentPrice - entryPrice else entryPrice - currentPrice
    val pipsPnl: Double get() = priceDelta / pair.pipSize
    val unrealizedPnl: Double
        get() = if (entryPrice > 0.0) stakeUsd * leverage * (priceDelta / entryPrice) else 0.0
    val roePercent: Double get() = if (stakeUsd > 0.0) (unrealizedPnl / stakeUsd) * 100.0 else 0.0
}

data class PendingOrder(
    val id: String,
    val pair: ForexPair,
    val direction: TradeDirection,
    val orderType: OrderType,
    val targetPrice: Double,
    val stakeUsd: Double,
    val leverage: Int,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val createdAtLabel: String
)

enum class CloseReason(val label: String) {
    MANUAL("Manual Close"),
    TAKE_PROFIT("Take Profit"),
    STOP_LOSS("Stop Loss"),
    STOP_OUT("Stop Out")
}

data class ClosedTrade(
    val id: String,
    val pair: ForexPair,
    val direction: TradeDirection,
    val stakeUsd: Double,
    val leverage: Int,
    val entryPrice: Double,
    val exitPrice: Double,
    val realizedPnl: Double,
    val pipsPnl: Double,
    val closeReason: CloseReason,
    val closedAtLabel: String
)

data class TradingAccountState(
    val balance: Double = 10000.0,
    val usedStake: Double = 0.0,
    val unrealizedPnl: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val totalTrades: Int = 0,
    val winningTrades: Int = 0
) {
    val equity: Double get() = balance + unrealizedPnl
    val freeCapital: Double get() = (equity - usedStake).coerceAtLeast(0.0)
    val winRate: Double get() = if (totalTrades > 0) (winningTrades.toDouble() / totalTrades) * 100.0 else 0.0
}
