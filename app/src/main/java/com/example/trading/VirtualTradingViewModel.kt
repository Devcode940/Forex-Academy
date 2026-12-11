package com.example.trading

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class PendingDrawAnchor(
    val candleIndex: Int,
    val price: Double
)

data class VirtualTradingUiState(
    val account: TradingAccountState = TradingAccountState(),
    val selectedPair: ForexPair = ForexPair.EUR_USD,
    val selectedTimeframe: Timeframe = Timeframe.M15,
    val candles: List<Candle> = emptyList(),
    val quotes: Map<ForexPair, PairQuote> = emptyMap(),
    val activeIndicators: Set<ChartIndicator> = setOf(
        ChartIndicator.EMA_20,
        ChartIndicator.VOLUME,
        ChartIndicator.RSI_14
    ),
    val activeDrawingTool: DrawingTool = DrawingTool.CURSOR,
    val pendingDrawAnchor: PendingDrawAnchor? = null,
    val drawings: Map<ForexPair, List<ChartDrawing>> = emptyMap(),
    val openPositions: List<VirtualPosition> = emptyList(),
    val pendingOrders: List<PendingOrder> = emptyList(),
    val tradeHistory: List<ClosedTrade> = emptyList(),
    val isMarketLive: Boolean = true,
    val simulationSpeed: Int = 1,
    val isLiveRateSynced: Boolean = false,
    val feedbackMessage: String? = null
) {
    val currentQuote: PairQuote? get() = quotes[selectedPair]
    val currentDrawings: List<ChartDrawing> get() = drawings[selectedPair].orEmpty()
}

class VirtualTradingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VirtualTradingUiState())
    val uiState: StateFlow<VirtualTradingUiState> = _uiState.asStateFlow()

    private val candleStore = mutableMapOf<Pair<ForexPair, Timeframe>, List<Candle>>()
    private val clockFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var tickCounter = 0

    init {
        initializeMarkets(anchorRates = emptyMap(), synced = false)
        viewModelScope.launch {
            val liveRates = MarketDataEngine.fetchLiveSpotRates()
            if (liveRates.isNotEmpty()) {
                initializeMarkets(anchorRates = liveRates, synced = true)
            }
        }
        startMarketTicker()
    }

    private fun initializeMarkets(anchorRates: Map<ForexPair, Double>, synced: Boolean) {
        val quotes = mutableMapOf<ForexPair, PairQuote>()
        ForexPair.entries.forEach { pair ->
            val anchor = anchorRates[pair] ?: pair.basePrice
            Timeframe.entries.forEach { tf ->
                candleStore[pair to tf] = MarketDataEngine.generateInitialCandles(
                    pair = pair,
                    timeframe = tf,
                    anchorPrice = anchor
                )
            }
            val tfCandles = candleStore[pair to Timeframe.M15].orEmpty()
            val mid = tfCandles.lastOrNull()?.close ?: anchor
            val halfSpread = pair.spreadPrice() / 2.0
            val high24 = tfCandles.maxOfOrNull { it.high } ?: (mid + pair.volatilityFactor * 3)
            val low24 = tfCandles.minOfOrNull { it.low } ?: (mid - pair.volatilityFactor * 3)
            val open24 = tfCandles.firstOrNull()?.open ?: mid
            quotes[pair] = PairQuote(
                pair = pair,
                bid = mid - halfSpread,
                ask = mid + halfSpread,
                openPrice = open24,
                high24h = high24,
                low24h = low24
            )
        }

        val current = _uiState.value
        _uiState.value = current.copy(
            quotes = quotes,
            candles = candleStore[current.selectedPair to current.selectedTimeframe].orEmpty(),
            isLiveRateSynced = synced
        )
    }

    private fun startMarketTicker() {
        viewModelScope.launch {
            while (isActive) {
                val speed = _uiState.value.simulationSpeed.coerceIn(1, 5)
                delay(900L / speed)
                if (_uiState.value.isMarketLive) {
                    processMarketTick()
                }
            }
        }
    }

    fun stepMarketOnce() {
        processMarketTick()
    }

    private fun processMarketTick() {
        tickCounter++
        val state = _uiState.value
        val updatedQuotes = state.quotes.toMutableMap()

        ForexPair.entries.forEach { pair ->
            // Advance selected timeframe or M15 baseline for each pair
            val activeTf = if (pair == state.selectedPair) state.selectedTimeframe else Timeframe.M15
            val prevCandles = candleStore[pair to activeTf].orEmpty()
            val nextCandles = MarketDataEngine.generateNextTick(
                pair = pair,
                timeframe = activeTf,
                currentCandles = prevCandles,
                tickCounter = tickCounter
            )
            candleStore[pair to activeTf] = nextCandles

            // Also keep the other timeframes for selectedPair synchronized at close
            val latestMid = nextCandles.lastOrNull()?.close ?: pair.basePrice
            if (pair == state.selectedPair) {
                Timeframe.entries.filter { it != activeTf }.forEach { otherTf ->
                    val otherList = candleStore[pair to otherTf].orEmpty().toMutableList()
                    if (otherList.isNotEmpty()) {
                        val last = otherList.last()
                        otherList[otherList.lastIndex] = last.copy(
                            close = latestMid,
                            high = maxOf(last.high, latestMid),
                            low = minOf(last.low, latestMid)
                        )
                        candleStore[pair to otherTf] = otherList
                    }
                }
            }

            val halfSpread = pair.spreadPrice() / 2.0
            val existingQ = updatedQuotes[pair]
            val openP = existingQ?.openPrice ?: latestMid
            val high24 = maxOf(existingQ?.high24h ?: latestMid, latestMid + halfSpread)
            val low24 = minOf(existingQ?.low24h ?: latestMid, latestMid - halfSpread)
            updatedQuotes[pair] = PairQuote(
                pair = pair,
                bid = latestMid - halfSpread,
                ask = latestMid + halfSpread,
                openPrice = openP,
                high24h = high24,
                low24h = low24
            )
        }

        evaluateOrdersAndPositions(updatedQuotes)
    }

    private fun evaluateOrdersAndPositions(quotes: Map<ForexPair, PairQuote>) {
        val state = _uiState.value
        val remainingPending = mutableListOf<PendingOrder>()
        val newlyOpened = mutableListOf<VirtualPosition>()
        var account = state.account
        var statusMsg = state.feedbackMessage

        // 1. Check pending Limit & Stop orders
        for (order in state.pendingOrders) {
            val quote = quotes[order.pair] ?: continue
            val fillPrice = if (order.direction == TradeDirection.BUY) quote.ask else quote.bid
            val shouldTrigger = when (order.orderType) {
                OrderType.LIMIT -> {
                    if (order.direction == TradeDirection.BUY) quote.ask <= order.targetPrice
                    else quote.bid >= order.targetPrice
                }
                OrderType.STOP -> {
                    if (order.direction == TradeDirection.BUY) quote.ask >= order.targetPrice
                    else quote.bid <= order.targetPrice
                }
                OrderType.MARKET -> true
            }

            if (shouldTrigger && account.freeCapital >= order.stakeUsd) {
                newlyOpened.add(
                    VirtualPosition(
                        id = "pos_${System.currentTimeMillis()}_${order.id}",
                        pair = order.pair,
                        direction = order.direction,
                        stakeUsd = order.stakeUsd,
                        leverage = order.leverage,
                        entryPrice = fillPrice,
                        stopLoss = order.stopLoss,
                        takeProfit = order.takeProfit,
                        currentPrice = if (order.direction == TradeDirection.BUY) quote.bid else quote.ask,
                        openedAtLabel = nowLabel()
                    )
                )
                account = account.copy(usedStake = account.usedStake + order.stakeUsd)
                statusMsg = "${order.direction.name} ${order.orderType.label} filled on ${order.pair.symbol} @ ${order.pair.formatPrice(fillPrice)}"
            } else {
                remainingPending.add(order)
            }
        }

        // 2. Update open positions & check SL / TP / Stop-Out
        val allPositions = newlyOpened + state.openPositions
        val survivingPositions = mutableListOf<VirtualPosition>()
        val newlyClosed = mutableListOf<ClosedTrade>()

        for (pos in allPositions) {
            val quote = quotes[pos.pair]
            val exitPrice = when {
                quote == null -> pos.currentPrice
                pos.direction == TradeDirection.BUY -> quote.bid
                else -> quote.ask
            }
            val updatedPos = pos.copy(currentPrice = exitPrice)
            val pnl = updatedPos.unrealizedPnl

            val closeReason: CloseReason? = when {
                pos.takeProfit != null && pos.direction == TradeDirection.BUY && exitPrice >= pos.takeProfit -> CloseReason.TAKE_PROFIT
                pos.takeProfit != null && pos.direction == TradeDirection.SELL && exitPrice <= pos.takeProfit -> CloseReason.TAKE_PROFIT
                pos.stopLoss != null && pos.direction == TradeDirection.BUY && exitPrice <= pos.stopLoss -> CloseReason.STOP_LOSS
                pos.stopLoss != null && pos.direction == TradeDirection.SELL && exitPrice >= pos.stopLoss -> CloseReason.STOP_LOSS
                pnl <= -pos.stakeUsd -> CloseReason.STOP_OUT
                else -> null
            }

            if (closeReason != null) {
                val clampedPnl = if (closeReason == CloseReason.STOP_OUT) -pos.stakeUsd else pnl
                newlyClosed.add(
                    ClosedTrade(
                        id = "cls_${System.currentTimeMillis()}_${pos.id}",
                        pair = pos.pair,
                        direction = pos.direction,
                        stakeUsd = pos.stakeUsd,
                        leverage = pos.leverage,
                        entryPrice = pos.entryPrice,
                        exitPrice = exitPrice,
                        realizedPnl = clampedPnl,
                        pipsPnl = updatedPos.pipsPnl,
                        closeReason = closeReason,
                        closedAtLabel = nowLabel()
                    )
                )
                account = account.copy(
                    balance = account.balance + clampedPnl,
                    usedStake = (account.usedStake - pos.stakeUsd).coerceAtLeast(0.0),
                    realizedPnl = account.realizedPnl + clampedPnl,
                    totalTrades = account.totalTrades + 1,
                    winningTrades = account.winningTrades + if (clampedPnl > 0) 1 else 0
                )
                val sign = if (clampedPnl >= 0) "+" else ""
                statusMsg = "${closeReason.label}: ${pos.pair.symbol} ($sign$${"%.2f".format(clampedPnl)})"
            } else {
                survivingPositions.add(updatedPos)
            }
        }

        val totalUnrealized = survivingPositions.sumOf { it.unrealizedPnl }
        account = account.copy(unrealizedPnl = totalUnrealized)

        _uiState.value = state.copy(
            account = account,
            quotes = quotes,
            candles = candleStore[state.selectedPair to state.selectedTimeframe].orEmpty(),
            openPositions = survivingPositions,
            pendingOrders = remainingPending,
            tradeHistory = newlyClosed + state.tradeHistory,
            feedbackMessage = statusMsg
        )
    }

    fun selectPair(pair: ForexPair) {
        val state = _uiState.value
        _uiState.value = state.copy(
            selectedPair = pair,
            pendingDrawAnchor = null,
            candles = candleStore[pair to state.selectedTimeframe].orEmpty()
        )
    }

    fun selectTimeframe(timeframe: Timeframe) {
        val state = _uiState.value
        _uiState.value = state.copy(
            selectedTimeframe = timeframe,
            pendingDrawAnchor = null,
            candles = candleStore[state.selectedPair to timeframe].orEmpty()
        )
    }

    fun toggleIndicator(indicator: ChartIndicator) {
        val state = _uiState.value
        val updated = state.activeIndicators.toMutableSet()
        if (!updated.add(indicator)) {
            updated.remove(indicator)
        }
        _uiState.value = state.copy(activeIndicators = updated)
    }

    fun selectDrawingTool(tool: DrawingTool) {
        _uiState.value = _uiState.value.copy(
            activeDrawingTool = tool,
            pendingDrawAnchor = null
        )
    }

    fun onChartTap(candleIndex: Int, price: Double) {
        val state = _uiState.value
        val pair = state.selectedPair
        val existing = state.drawings[pair].orEmpty()

        when (state.activeDrawingTool) {
            DrawingTool.CURSOR -> Unit
            DrawingTool.HORIZONTAL_LINE -> {
                val line = ChartDrawing.HorizontalLine(
                    id = "hl_${System.currentTimeMillis()}",
                    price = price,
                    color = Color(0xFFD4AF37),
                    label = pair.formatPrice(price)
                )
                _uiState.value = state.copy(
                    drawings = state.drawings + (pair to (existing + line)),
                    feedbackMessage = "Added Horizontal S/R at ${pair.formatPrice(price)}"
                )
            }
            DrawingTool.TREND_LINE -> {
                val anchor = state.pendingDrawAnchor
                if (anchor == null) {
                    _uiState.value = state.copy(
                        pendingDrawAnchor = PendingDrawAnchor(candleIndex, price),
                        feedbackMessage = "Tap second point on chart to complete Trendline"
                    )
                } else {
                    val trend = ChartDrawing.TrendLine(
                        id = "tl_${System.currentTimeMillis()}",
                        startIndex = anchor.candleIndex,
                        startPrice = anchor.price,
                        endIndex = candleIndex,
                        endPrice = price
                    )
                    _uiState.value = state.copy(
                        pendingDrawAnchor = null,
                        drawings = state.drawings + (pair to (existing + trend)),
                        feedbackMessage = "Trendline placed"
                    )
                }
            }
            DrawingTool.FIB_RETRACEMENT -> {
                val anchor = state.pendingDrawAnchor
                if (anchor == null) {
                    _uiState.value = state.copy(
                        pendingDrawAnchor = PendingDrawAnchor(candleIndex, price),
                        feedbackMessage = "Tap swing end point on chart for Fibonacci levels"
                    )
                } else {
                    val fib = ChartDrawing.FibRetracement(
                        id = "fib_${System.currentTimeMillis()}",
                        startIndex = anchor.candleIndex,
                        startPrice = anchor.price,
                        endIndex = candleIndex,
                        endPrice = price
                    )
                    _uiState.value = state.copy(
                        pendingDrawAnchor = null,
                        drawings = state.drawings + (pair to (existing + fib)),
                        feedbackMessage = "Fibonacci Retracement added"
                    )
                }
            }
            DrawingTool.LONG_RULER, DrawingTool.SHORT_RULER -> {
                val isLong = state.activeDrawingTool == DrawingTool.LONG_RULER
                val slOffset = pair.pipSize * 20.0
                val tpOffset = pair.pipSize * 40.0
                val ruler = ChartDrawing.PositionRuler(
                    id = "rr_${System.currentTimeMillis()}",
                    isLong = isLong,
                    entryIndex = candleIndex,
                    entryPrice = price,
                    stopLossPrice = if (isLong) price - slOffset else price + slOffset,
                    takeProfitPrice = if (isLong) price + tpOffset else price - tpOffset
                )
                _uiState.value = state.copy(
                    drawings = state.drawings + (pair to (existing + ruler)),
                    feedbackMessage = "${if (isLong) "Long" else "Short"} 1:2 R:R tool placed @ ${pair.formatPrice(price)}"
                )
            }
        }
    }

    fun undoLastDrawing() {
        val state = _uiState.value
        val pair = state.selectedPair
        val existing = state.drawings[pair].orEmpty()
        if (existing.isNotEmpty()) {
            _uiState.value = state.copy(
                drawings = state.drawings + (pair to existing.dropLast(1)),
                pendingDrawAnchor = null
            )
        }
    }

    fun clearDrawings() {
        val state = _uiState.value
        val pair = state.selectedPair
        _uiState.value = state.copy(
            drawings = state.drawings - pair,
            pendingDrawAnchor = null,
            feedbackMessage = "Cleared chart drawings for ${pair.symbol}"
        )
    }

    fun toggleMarketLive() {
        val next = !_uiState.value.isMarketLive
        _uiState.value = _uiState.value.copy(
            isMarketLive = next,
            feedbackMessage = if (next) "Market stream resumed" else "Market stream paused"
        )
    }

    fun cycleSpeed() {
        val nextSpeed = when (_uiState.value.simulationSpeed) {
            1 -> 2
            2 -> 5
            else -> 1
        }
        _uiState.value = _uiState.value.copy(
            simulationSpeed = nextSpeed,
            feedbackMessage = "Simulation speed: ${nextSpeed}x"
        )
    }

    fun placeOrder(
        direction: TradeDirection,
        orderType: OrderType,
        stakeUsd: Double,
        leverage: Int,
        targetPrice: Double?,
        stopLoss: Double?,
        takeProfit: Double?
    ) {
        val state = _uiState.value
        val pair = state.selectedPair
        val quote = state.currentQuote ?: return

        if (stakeUsd < 10.0 || stakeUsd > 100.0) {
            _uiState.value = state.copy(feedbackMessage = "Stake must be between $10 and $100")
            return
        }
        if (state.account.freeCapital < stakeUsd) {
            _uiState.value = state.copy(feedbackMessage = "Insufficient free capital ($${"%.2f".format(state.account.freeCapital)})")
            return
        }

        val entryReference = if (orderType == OrderType.MARKET) {
            if (direction == TradeDirection.BUY) quote.ask else quote.bid
        } else {
            targetPrice ?: run {
                _uiState.value = state.copy(feedbackMessage = "Enter a valid target price for ${orderType.label} order")
                return
            }
        }

        // Validate SL and TP direction
        if (stopLoss != null) {
            val slInvalid = if (direction == TradeDirection.BUY) stopLoss >= entryReference else stopLoss <= entryReference
            if (slInvalid) {
                _uiState.value = state.copy(
                    feedbackMessage = if (direction == TradeDirection.BUY)
                        "Stop Loss must be below entry price" else "Stop Loss must be above entry price"
                )
                return
            }
        }
        if (takeProfit != null) {
            val tpInvalid = if (direction == TradeDirection.BUY) takeProfit <= entryReference else takeProfit >= entryReference
            if (tpInvalid) {
                _uiState.value = state.copy(
                    feedbackMessage = if (direction == TradeDirection.BUY)
                        "Take Profit must be above entry price" else "Take Profit must be below entry price"
                )
                return
            }
        }

        if (orderType == OrderType.MARKET) {
            val markPrice = if (direction == TradeDirection.BUY) quote.bid else quote.ask
            val position = VirtualPosition(
                id = "pos_${System.currentTimeMillis()}",
                pair = pair,
                direction = direction,
                stakeUsd = stakeUsd,
                leverage = leverage,
                entryPrice = entryReference,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                currentPrice = markPrice,
                openedAtLabel = nowLabel()
            )
            val updatedPositions = listOf(position) + state.openPositions
            val newAccount = state.account.copy(
                usedStake = state.account.usedStake + stakeUsd,
                unrealizedPnl = updatedPositions.sumOf { it.unrealizedPnl }
            )
            _uiState.value = state.copy(
                account = newAccount,
                openPositions = updatedPositions,
                feedbackMessage = "Opened ${direction.name} ${pair.symbol} ($${stakeUsd.toInt()} @ ${leverage}x)"
            )
        } else {
            val pending = PendingOrder(
                id = "ord_${System.currentTimeMillis()}",
                pair = pair,
                direction = direction,
                orderType = orderType,
                targetPrice = entryReference,
                stakeUsd = stakeUsd,
                leverage = leverage,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                createdAtLabel = nowLabel()
            )
            _uiState.value = state.copy(
                pendingOrders = listOf(pending) + state.pendingOrders,
                feedbackMessage = "Placed ${direction.name} ${orderType.label} @ ${pair.formatPrice(entryReference)}"
            )
        }
    }

    fun modifyPositionSlTp(positionId: String, newSl: Double?, newTp: Double?) {
        val state = _uiState.value
        val updated = state.openPositions.map { pos ->
            if (pos.id == positionId) pos.copy(stopLoss = newSl, takeProfit = newTp) else pos
        }
        _uiState.value = state.copy(
            openPositions = updated,
            feedbackMessage = "Updated SL/TP levels"
        )
    }

    fun closePosition(positionId: String) {
        val state = _uiState.value
        val pos = state.openPositions.find { it.id == positionId } ?: return
        val pnl = pos.unrealizedPnl
        val closed = ClosedTrade(
            id = "cls_${System.currentTimeMillis()}",
            pair = pos.pair,
            direction = pos.direction,
            stakeUsd = pos.stakeUsd,
            leverage = pos.leverage,
            entryPrice = pos.entryPrice,
            exitPrice = pos.currentPrice,
            realizedPnl = pnl,
            pipsPnl = pos.pipsPnl,
            closeReason = CloseReason.MANUAL,
            closedAtLabel = nowLabel()
        )
        val remaining = state.openPositions.filterNot { it.id == positionId }
        val newAccount = state.account.copy(
            balance = state.account.balance + pnl,
            usedStake = (state.account.usedStake - pos.stakeUsd).coerceAtLeast(0.0),
            unrealizedPnl = remaining.sumOf { it.unrealizedPnl },
            realizedPnl = state.account.realizedPnl + pnl,
            totalTrades = state.account.totalTrades + 1,
            winningTrades = state.account.winningTrades + if (pnl > 0) 1 else 0
        )
        val sign = if (pnl >= 0) "+" else ""
        _uiState.value = state.copy(
            account = newAccount,
            openPositions = remaining,
            tradeHistory = listOf(closed) + state.tradeHistory,
            feedbackMessage = "Closed ${pos.pair.symbol} ($sign$${"%.2f".format(pnl)})"
        )
    }

    fun cancelPendingOrder(orderId: String) {
        val state = _uiState.value
        _uiState.value = state.copy(
            pendingOrders = state.pendingOrders.filterNot { it.id == orderId },
            feedbackMessage = "Cancelled pending order"
        )
    }

    fun resetAccount(startingBalance: Double = 10000.0) {
        val state = _uiState.value
        _uiState.value = state.copy(
            account = TradingAccountState(balance = startingBalance),
            openPositions = emptyList(),
            pendingOrders = emptyList(),
            tradeHistory = emptyList(),
            feedbackMessage = "Virtual account reset to $${"%,.2f".format(startingBalance)}"
        )
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    private fun nowLabel(): String = clockFormat.format(Date())
}
