package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trading.*
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val BullColor = Color(0xFF26A69A)
private val BearColor = Color(0xFFEF5350)
private val Ema20Color = Color(0xFFD4AF37)
private val Ema50Color = Color(0xFF38BDF8)
private val BbColor = Color(0xFFA78BFA)
private val GridColor = Color(0xFF1E293B)

@Composable
fun LightweightCandlestickChart(
    pair: ForexPair,
    timeframe: Timeframe,
    candles: List<Candle>,
    quote: PairQuote?,
    activeIndicators: Set<ChartIndicator>,
    activeTool: DrawingTool,
    pendingAnchor: PendingDrawAnchor?,
    drawings: List<ChartDrawing>,
    openPositions: List<VirtualPosition>,
    pendingOrders: List<PendingOrder>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onChartTap: (candleIndex: Int, price: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var visibleCount by remember { mutableIntStateOf(42) }
    var panOffsetCandles by remember { mutableFloatStateOf(0f) }
    var crosshairVisibleIndex by remember { mutableStateOf<Int?>(null) }
    var crosshairYRatio by remember { mutableStateOf<Float?>(null) }

    // Auto-reset pan when switching pair/timeframe
    LaunchedEffect(pair, timeframe) {
        panOffsetCandles = 0f
        crosshairVisibleIndex = null
        crosshairYRatio = null
    }

    val total = candles.size
    val clampedVisible = visibleCount.coerceIn(18, max(18, total))
    val maxPan = (total - clampedVisible).coerceAtLeast(0).toFloat()
    val safePan = panOffsetCandles.coerceIn(0f, maxPan)
    val endIdx = (total - safePan.roundToInt()).coerceIn(clampedVisible.coerceAtMost(total), total)
    val startIdx = (endIdx - clampedVisible).coerceAtLeast(0)
    val visibleCandles = remember(candles, startIdx, endIdx) {
        if (candles.isEmpty()) emptyList() else candles.subList(startIdx, endIdx)
    }

    // Precompute indicators over full candle list, then slice to visible window
    val ema20 = remember(candles, activeIndicators) {
        if (ChartIndicator.EMA_20 in activeIndicators) IndicatorCalculator.calculateEma(candles, 20) else emptyList()
    }
    val ema50 = remember(candles, activeIndicators) {
        if (ChartIndicator.EMA_50 in activeIndicators) IndicatorCalculator.calculateEma(candles, 50) else emptyList()
    }
    val bollinger = remember(candles, activeIndicators) {
        if (ChartIndicator.BOLLINGER in activeIndicators) IndicatorCalculator.calculateBollingerBands(candles) else null
    }
    val rsi = remember(candles, activeIndicators) {
        if (ChartIndicator.RSI_14 in activeIndicators) IndicatorCalculator.calculateRsi(candles, 14) else emptyList()
    }
    val macd = remember(candles, activeIndicators) {
        if (ChartIndicator.MACD in activeIndicators) IndicatorCalculator.calculateMacd(candles) else null
    }

    // Price range across visible candles + overlays
    val (minPrice, maxPrice) = remember(visibleCandles, quote, openPositions) {
        if (visibleCandles.isEmpty()) {
            (pair.basePrice - pair.volatilityFactor * 5) to (pair.basePrice + pair.volatilityFactor * 5)
        } else {
            var lo = visibleCandles.minOf { it.low }
            var hi = visibleCandles.maxOf { it.high }
            quote?.let {
                lo = min(lo, it.bid)
                hi = max(hi, it.ask)
            }
            val pad = (hi - lo).coerceAtLeast(pair.pipSize * 10) * 0.12
            (lo - pad) to (hi + pad)
        }
    }

    val inspectedCandle = crosshairVisibleIndex?.let { idx ->
        visibleCandles.getOrNull(idx)
    } ?: visibleCandles.lastOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkNavy)
            .border(1.dp, CardNavy, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        // Top OHLC & Chart Controls Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${pair.symbol} • ${timeframe.label}",
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    inspectedCandle?.let { c ->
                        val pct = if (c.open != 0.0) ((c.close - c.open) / c.open) * 100.0 else 0.0
                        val color = if (c.isBullish) BullColor else BearColor
                        Text(
                            text = "${if (pct >= 0) "+" else ""}${"%.2f".format(pct)}%",
                            color = color,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                }
                inspectedCandle?.let { c ->
                    Text(
                        text = "O ${pair.formatPrice(c.open)}  H ${pair.formatPrice(c.high)}  L ${pair.formatPrice(c.low)}  C ${pair.formatPrice(c.close)}",
                        color = TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }

            // Zoom & Fullscreen Controls
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { visibleCount = (visibleCount - 8).coerceAtLeast(18) },
                    modifier = Modifier.size(32.dp).testTag("chart_zoom_in")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = TextWhite, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = { visibleCount = (visibleCount + 8).coerceAtMost(max(18, total)) },
                    modifier = Modifier.size(32.dp).testTag("chart_zoom_out")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = TextWhite, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = {
                        panOffsetCandles = 0f
                        crosshairVisibleIndex = null
                        crosshairYRatio = null
                    },
                    modifier = Modifier.size(32.dp).testTag("chart_reset_view")
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset View", tint = PrimaryGold, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(32.dp).testTag("chart_fullscreen_toggle")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Toggle Chart Size",
                        tint = PrimaryGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Main Candlestick Canvas
        val chartHeight: Dp = if (isExpanded) 340.dp else 240.dp
        val priceAxisWidthDp = 64.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .background(Color(0xFF070D1F), RoundedCornerShape(8.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("lightweight_candlestick_canvas")
                    .pointerInput(visibleCandles, minPrice, maxPrice, activeTool) {
                        detectTapGestures { offset ->
                            val axisPx = priceAxisWidthDp.toPx()
                            val plotWidth = (size.width - axisPx).coerceAtLeast(1f)
                            val plotHeight = (size.height - 22.dp.toPx()).coerceAtLeast(1f)
                            if (offset.x <= plotWidth && offset.y <= plotHeight && visibleCandles.isNotEmpty()) {
                                val stepX = plotWidth / visibleCandles.size
                                val relIdx = (offset.x / stepX).toInt().coerceIn(0, visibleCandles.lastIndex)
                                val tappedCandle = visibleCandles[relIdx]
                                val ratioY = (offset.y / plotHeight).coerceIn(0f, 1f)
                                val tappedPrice = maxPrice - ratioY * (maxPrice - minPrice)

                                if (activeTool == DrawingTool.CURSOR) {
                                    crosshairVisibleIndex = relIdx
                                    crosshairYRatio = ratioY
                                } else {
                                    onChartTap(tappedCandle.index, tappedPrice)
                                }
                            }
                        }
                    }
                    .pointerInput(total, clampedVisible) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val axisPx = priceAxisWidthDp.toPx()
                            val plotWidth = (size.width - axisPx).coerceAtLeast(1f)
                            val pxPerCandle = plotWidth / clampedVisible.toFloat()
                            if (pxPerCandle > 0f) {
                                val deltaCandles = dragAmount / pxPerCandle
                                panOffsetCandles = (panOffsetCandles + deltaCandles).coerceIn(0f, maxPan)
                            }
                        }
                    }
            ) {
                if (visibleCandles.isEmpty()) return@Canvas
                val axisWidth = priceAxisWidthDp.toPx()
                val timeAxisHeight = 20.dp.toPx()
                val plotWidth = (size.width - axisWidth).coerceAtLeast(1f)
                val plotHeight = (size.height - timeAxisHeight).coerceAtLeast(1f)
                val priceSpan = (maxPrice - minPrice).coerceAtLeast(pair.pipSize)

                fun priceToY(p: Double): Float {
                    return (((maxPrice - p) / priceSpan) * plotHeight).toFloat()
                }

                val stepX = plotWidth / visibleCandles.size.toFloat()
                fun candleX(localIdx: Int): Float = localIdx * stepX + stepX / 2f

                // 1. Grid lines + Price axis labels
                val textPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#8D99AE")
                    textSize = 9.5.sp.toPx()
                    isAntiAlias = true
                }
                val gridSteps = 5
                for (g in 0..gridSteps) {
                    val y = (g.toFloat() / gridSteps) * plotHeight
                    drawLine(
                        color = GridColor,
                        start = Offset(0f, y),
                        end = Offset(plotWidth, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    val labelPrice = maxPrice - (g.toDouble() / gridSteps) * priceSpan
                    drawContext.canvas.nativeCanvas.drawText(
                        pair.formatPrice(labelPrice),
                        plotWidth + 6.dp.toPx(),
                        y + 4.dp.toPx(),
                        textPaint
                    )
                }

                // Vertical axis separator
                drawLine(
                    color = GridColor,
                    start = Offset(plotWidth, 0f),
                    end = Offset(plotWidth, plotHeight),
                    strokeWidth = 1.5f
                )

                // 2. Volume Histogram (bottom 18% of plot)
                if (ChartIndicator.VOLUME in activeIndicators) {
                    val maxVol = visibleCandles.maxOfOrNull { it.volume }?.coerceAtLeast(1f) ?: 1f
                    val maxVolH = plotHeight * 0.18f
                    visibleCandles.forEachIndexed { idx, c ->
                        val h = (c.volume / maxVol) * maxVolH
                        val col = if (c.isBullish) BullColor.copy(alpha = 0.25f) else BearColor.copy(alpha = 0.25f)
                        drawRect(
                            color = col,
                            topLeft = Offset(idx * stepX + stepX * 0.18f, plotHeight - h),
                            size = Size(stepX * 0.64f, h)
                        )
                    }
                }

                // 3. Bollinger Bands
                if (bollinger != null) {
                    drawBandOverlay(
                        valuesUpper = bollinger.upper,
                        valuesMiddle = bollinger.middle,
                        valuesLower = bollinger.lower,
                        startIdx = startIdx,
                        visibleCount = visibleCandles.size,
                        candleX = ::candleX,
                        priceToY = ::priceToY
                    )
                }

                // 4. EMA 20 & EMA 50 Overlays
                if (ema20.isNotEmpty()) {
                    drawLineOverlay(ema20, startIdx, visibleCandles.size, ::candleX, ::priceToY, Ema20Color)
                }
                if (ema50.isNotEmpty()) {
                    drawLineOverlay(ema50, startIdx, visibleCandles.size, ::candleX, ::priceToY, Ema50Color)
                }

                // 5. Candlesticks
                val bodyWidth = (stepX * 0.66f).coerceIn(3f, 24f)
                visibleCandles.forEachIndexed { idx, c ->
                    val cx = candleX(idx)
                    val color = if (c.isBullish) BullColor else BearColor
                    val yHigh = priceToY(c.high)
                    val yLow = priceToY(c.low)
                    val yOpen = priceToY(c.open)
                    val yClose = priceToY(c.close)

                    // Wick
                    drawLine(
                        color = color,
                        start = Offset(cx, yHigh),
                        end = Offset(cx, yLow),
                        strokeWidth = 1.6.dp.toPx().coerceIn(1.5f, 3f)
                    )

                    // Body
                    val top = min(yOpen, yClose)
                    val bodyH = max(abs(yClose - yOpen), 2.5f)
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - bodyWidth / 2f, top),
                        size = Size(bodyWidth, bodyH)
                    )
                }

                // 6. User Chart Drawings
                val firstVisibleGlobalIdx = visibleCandles.first().index
                drawUserDrawings(
                    drawings = drawings,
                    pendingAnchor = pendingAnchor,
                    firstVisibleIdx = firstVisibleGlobalIdx,
                    visibleSize = visibleCandles.size,
                    stepX = stepX,
                    plotWidth = plotWidth,
                    plotHeight = plotHeight,
                    priceToY = ::priceToY,
                    pair = pair
                )

                // 7. Open Positions & Pending Orders lines on chart
                openPositions.filter { it.pair == pair }.forEach { pos ->
                    val entryY = priceToY(pos.entryPrice).coerceIn(0f, plotHeight)
                    val lineCol = if (pos.direction == TradeDirection.BUY) BullColor else BearColor
                    drawPriceLineWithBadge(
                        y = entryY,
                        plotWidth = plotWidth,
                        axisWidth = axisWidth,
                        color = lineCol,
                        badgeText = pair.formatPrice(pos.entryPrice),
                        tagText = "${pos.direction.name} $${pos.stakeUsd.toInt()}",
                        dashed = false
                    )
                    pos.takeProfit?.let { tp ->
                        val tpY = priceToY(tp).coerceIn(0f, plotHeight)
                        drawPriceLineWithBadge(tpY, plotWidth, axisWidth, BullColor, pair.formatPrice(tp), "TP", dashed = true)
                    }
                    pos.stopLoss?.let { sl ->
                        val slY = priceToY(sl).coerceIn(0f, plotHeight)
                        drawPriceLineWithBadge(slY, plotWidth, axisWidth, BearColor, pair.formatPrice(sl), "SL", dashed = true)
                    }
                }

                pendingOrders.filter { it.pair == pair }.forEach { ord ->
                    val ordY = priceToY(ord.targetPrice).coerceIn(0f, plotHeight)
                    drawPriceLineWithBadge(
                        y = ordY,
                        plotWidth = plotWidth,
                        axisWidth = axisWidth,
                        color = PrimaryGold,
                        badgeText = pair.formatPrice(ord.targetPrice),
                        tagText = "${ord.direction.name} ${ord.orderType.label}",
                        dashed = true
                    )
                }

                // 8. Live Current Market Price Line & Axis Pill
                val livePrice = quote?.mid ?: visibleCandles.last().close
                val liveY = priceToY(livePrice).coerceIn(0f, plotHeight)
                val liveCol = if (visibleCandles.last().isBullish) BullColor else BearColor
                drawPriceLineWithBadge(
                    y = liveY,
                    plotWidth = plotWidth,
                    axisWidth = axisWidth,
                    color = liveCol,
                    badgeText = pair.formatPrice(livePrice),
                    tagText = null,
                    dashed = true
                )

                // 9. Crosshair Inspection
                val chIdx = crosshairVisibleIndex
                val chYRatio = crosshairYRatio
                if (chIdx != null && chIdx in visibleCandles.indices && chYRatio != null) {
                    val cx = candleX(chIdx)
                    val cy = chYRatio * plotHeight
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, plotHeight),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = Offset(0f, cy),
                        end = Offset(plotWidth, cy),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                    )
                    val chPrice = maxPrice - chYRatio * priceSpan
                    drawPriceLineWithBadge(
                        y = cy,
                        plotWidth = plotWidth,
                        axisWidth = axisWidth,
                        color = CardNavy,
                        badgeText = pair.formatPrice(chPrice),
                        tagText = null,
                        dashed = false
                    )
                }

                // 10. Bottom Time Labels
                val timePaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#8D99AE")
                    textSize = 9.sp.toPx()
                    isAntiAlias = true
                }
                val labelStep = max(1, visibleCandles.size / 4)
                for (i in visibleCandles.indices step labelStep) {
                    val x = candleX(i)
                    if (x < plotWidth - 28.dp.toPx()) {
                        drawContext.canvas.nativeCanvas.drawText(
                            visibleCandles[i].timestampLabel,
                            x - 12.dp.toPx(),
                            plotHeight + 14.dp.toPx(),
                            timePaint
                        )
                    }
                }
            }
        }

        // RSI (14) Oscillator Sub-pane
        if (ChartIndicator.RSI_14 in activeIndicators && rsi.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            RsiSubPane(rsiValues = rsi, startIdx = startIdx, endIdx = endIdx)
        }

        // MACD Sub-pane
        if (ChartIndicator.MACD in activeIndicators && macd != null) {
            Spacer(modifier = Modifier.height(6.dp))
            MacdSubPane(macd = macd, startIdx = startIdx, endIdx = endIdx)
        }
    }
}

private fun DrawScope.drawLineOverlay(
    values: List<Double?>,
    startIdx: Int,
    visibleCount: Int,
    candleX: (Int) -> Float,
    priceToY: (Double) -> Float,
    color: Color
) {
    val path = Path()
    var started = false
    for (local in 0 until visibleCount) {
        val v = values.getOrNull(startIdx + local) ?: continue
        val pt = Offset(candleX(local), priceToY(v))
        if (!started) {
            path.moveTo(pt.x, pt.y)
            started = true
        } else {
            path.lineTo(pt.x, pt.y)
        }
    }
    if (started) {
        drawPath(path = path, color = color, style = Stroke(width = 1.6.dp.toPx()))
    }
}

private fun DrawScope.drawBandOverlay(
    valuesUpper: List<Double?>,
    valuesMiddle: List<Double?>,
    valuesLower: List<Double?>,
    startIdx: Int,
    visibleCount: Int,
    candleX: (Int) -> Float,
    priceToY: (Double) -> Float
) {
    drawLineOverlay(valuesUpper, startIdx, visibleCount, candleX, priceToY, BbColor.copy(alpha = 0.8f))
    drawLineOverlay(valuesMiddle, startIdx, visibleCount, candleX, priceToY, BbColor.copy(alpha = 0.45f))
    drawLineOverlay(valuesLower, startIdx, visibleCount, candleX, priceToY, BbColor.copy(alpha = 0.8f))
}

private fun DrawScope.drawUserDrawings(
    drawings: List<ChartDrawing>,
    pendingAnchor: PendingDrawAnchor?,
    firstVisibleIdx: Int,
    visibleSize: Int,
    stepX: Float,
    plotWidth: Float,
    plotHeight: Float,
    priceToY: (Double) -> Float,
    pair: ForexPair
) {
    fun globalIdxToX(gIdx: Int): Float = (gIdx - firstVisibleIdx) * stepX + stepX / 2f

    pendingAnchor?.let { anchor ->
        val ax = globalIdxToX(anchor.candleIndex)
        val ay = priceToY(anchor.price)
        drawCircle(color = PrimaryGold, radius = 5.dp.toPx(), center = Offset(ax, ay))
    }

    drawings.forEach { drawing ->
        when (drawing) {
            is ChartDrawing.HorizontalLine -> {
                val y = priceToY(drawing.price).coerceIn(0f, plotHeight)
                drawLine(
                    color = drawing.color,
                    start = Offset(0f, y),
                    end = Offset(plotWidth, y),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
            is ChartDrawing.TrendLine -> {
                val x1 = globalIdxToX(drawing.startIndex)
                val y1 = priceToY(drawing.startPrice)
                val x2 = globalIdxToX(drawing.endIndex)
                val y2 = priceToY(drawing.endPrice)
                drawLine(color = PrimaryGold, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 2.dp.toPx())
                drawCircle(color = PrimaryGold, radius = 4.dp.toPx(), center = Offset(x1, y1))
                drawCircle(color = PrimaryGold, radius = 4.dp.toPx(), center = Offset(x2, y2))
            }
            is ChartDrawing.FibRetracement -> {
                val x1 = globalIdxToX(drawing.startIndex).coerceIn(0f, plotWidth)
                val x2 = globalIdxToX(drawing.endIndex).coerceIn(0f, plotWidth)
                val leftX = min(x1, x2)
                val rightX = max(x1, x2).coerceAtLeast(leftX + 80.dp.toPx()).coerceAtMost(plotWidth)
                val diff = drawing.endPrice - drawing.startPrice
                val levels = listOf(0.0, 0.236, 0.382, 0.5, 0.618, 0.786, 1.0)
                val labelPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#F3E5AB")
                    textSize = 9.sp.toPx()
                    isAntiAlias = true
                }
                // Golden zone fill between 0.382 and 0.618
                val y382 = priceToY(drawing.endPrice - diff * 0.382).coerceIn(0f, plotHeight)
                val y618 = priceToY(drawing.endPrice - diff * 0.618).coerceIn(0f, plotHeight)
                drawRect(
                    color = PrimaryGold.copy(alpha = 0.12f),
                    topLeft = Offset(leftX, min(y382, y618)),
                    size = Size(rightX - leftX, abs(y618 - y382))
                )
                levels.forEach { ratio ->
                    val priceLevel = drawing.endPrice - diff * ratio
                    val y = priceToY(priceLevel).coerceIn(0f, plotHeight)
                    drawLine(
                        color = PrimaryGold.copy(alpha = 0.75f),
                        start = Offset(leftX, y),
                        end = Offset(rightX, y),
                        strokeWidth = 1.1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${"%.1f".format(ratio * 100)}% (${pair.formatPrice(priceLevel)})",
                        leftX + 4.dp.toPx(),
                        y - 3.dp.toPx(),
                        labelPaint
                    )
                }
            }
            is ChartDrawing.PositionRuler -> {
                val startX = globalIdxToX(drawing.entryIndex).coerceIn(0f, plotWidth - 50.dp.toPx())
                val boxW = (visibleSize * stepX * 0.22f).coerceIn(70.dp.toPx(), plotWidth - startX)
                val yEntry = priceToY(drawing.entryPrice).coerceIn(0f, plotHeight)
                val yTp = priceToY(drawing.takeProfitPrice).coerceIn(0f, plotHeight)
                val ySl = priceToY(drawing.stopLossPrice).coerceIn(0f, plotHeight)

                // Profit zone
                drawRect(
                    color = BullColor.copy(alpha = 0.22f),
                    topLeft = Offset(startX, min(yEntry, yTp)),
                    size = Size(boxW, abs(yTp - yEntry))
                )
                // Stop Loss zone
                drawRect(
                    color = BearColor.copy(alpha = 0.22f),
                    topLeft = Offset(startX, min(yEntry, ySl)),
                    size = Size(boxW, abs(ySl - yEntry))
                )
                drawLine(color = Color.White, start = Offset(startX, yEntry), end = Offset(startX + boxW, yEntry), strokeWidth = 1.5.dp.toPx())
                val labelPaint = Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 9.5.sp.toPx()
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "${if (drawing.isLong) "LONG" else "SHORT"} 1:2 R:R",
                    startX + 4.dp.toPx(),
                    yEntry - 4.dp.toPx(),
                    labelPaint
                )
            }
        }
    }
}

private fun DrawScope.drawPriceLineWithBadge(
    y: Float,
    plotWidth: Float,
    axisWidth: Float,
    color: Color,
    badgeText: String,
    tagText: String?,
    dashed: Boolean
) {
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(plotWidth, y),
        strokeWidth = 1.2.dp.toPx(),
        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null
    )
    // Axis badge
    val badgeH = 16.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(plotWidth + 2.dp.toPx(), y - badgeH / 2f),
        size = Size(axisWidth - 4.dp.toPx(), badgeH)
    )
    val badgePaint = Paint().apply {
        this.color = android.graphics.Color.WHITE
        textSize = 9.sp.toPx()
        isFakeBoldText = true
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(
        badgeText,
        plotWidth + 6.dp.toPx(),
        y + 3.dp.toPx(),
        badgePaint
    )
    if (!tagText.isNullOrBlank()) {
        drawContext.canvas.nativeCanvas.drawText(
            tagText,
            6.dp.toPx(),
            y - 4.dp.toPx(),
            badgePaint
        )
    }
}

@Composable
private fun RsiSubPane(rsiValues: List<Double?>, startIdx: Int, endIdx: Int) {
    val visibleRsi = rsiValues.subList(startIdx.coerceIn(0, rsiValues.size), endIdx.coerceIn(0, rsiValues.size))
    val latestRsi = visibleRsi.lastOrNull { it != null }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF070D1F), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("RSI (14)", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = latestRsi?.let { "%.1f".format(it) } ?: "--",
                color = when {
                    latestRsi != null && latestRsi >= 70.0 -> BearColor
                    latestRsi != null && latestRsi <= 30.0 -> BullColor
                    else -> PrimaryGold
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
            if (visibleRsi.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val y70 = h * (1f - 0.7f)
            val y30 = h * (1f - 0.3f)
            drawLine(BearColor.copy(alpha = 0.4f), Offset(0f, y70), Offset(w, y70), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
            drawLine(BullColor.copy(alpha = 0.4f), Offset(0f, y30), Offset(w, y30), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))

            val stepX = w / visibleRsi.size.toFloat()
            val path = Path()
            var started = false
            visibleRsi.forEachIndexed { idx, v ->
                if (v != null) {
                    val pt = Offset(idx * stepX + stepX / 2f, h * (1f - (v.toFloat() / 100f)).coerceIn(0f, 1f))
                    if (!started) {
                        path.moveTo(pt.x, pt.y)
                        started = true
                    } else {
                        path.lineTo(pt.x, pt.y)
                    }
                }
            }
            if (started) drawPath(path, PrimaryGold, style = Stroke(width = 1.5.dp.toPx()))
        }
    }
}

@Composable
private fun MacdSubPane(macd: MacdResult, startIdx: Int, endIdx: Int) {
    val safeStart = startIdx.coerceIn(0, macd.macdLine.size)
    val safeEnd = endIdx.coerceIn(safeStart, macd.macdLine.size)
    val visMacd = macd.macdLine.subList(safeStart, safeEnd)
    val visSig = macd.signalLine.subList(safeStart, safeEnd)
    val visHist = macd.histogram.subList(safeStart, safeEnd)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF070D1F), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text("MACD (12, 26, 9)", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
            val allVals = (visMacd + visSig + visHist).filterNotNull()
            if (allVals.isEmpty()) return@Canvas
            val maxAbs = allVals.maxOf { abs(it) }.coerceAtLeast(1e-6)
            val w = size.width
            val h = size.height
            val midY = h / 2f
            drawLine(GridColor, Offset(0f, midY), Offset(w, midY), 1f)

            val stepX = w / visMacd.size.toFloat()
            visHist.forEachIndexed { idx, hv ->
                if (hv != null) {
                    val barH = ((hv / maxAbs) * (h * 0.45f)).toFloat()
                    val col = if (hv >= 0) BullColor.copy(alpha = 0.65f) else BearColor.copy(alpha = 0.65f)
                    val top = if (hv >= 0) midY - barH else midY
                    drawRect(col, Offset(idx * stepX + stepX * 0.2f, top), Size(stepX * 0.6f, abs(barH)))
                }
            }
            val macdPath = Path()
            var mStarted = false
            visMacd.forEachIndexed { idx, v ->
                if (v != null) {
                    val y = midY - ((v / maxAbs) * (h * 0.45f)).toFloat()
                    val x = idx * stepX + stepX / 2f
                    if (!mStarted) { macdPath.moveTo(x, y); mStarted = true } else macdPath.lineTo(x, y)
                }
            }
            if (mStarted) drawPath(macdPath, Ema50Color, style = Stroke(width = 1.4.dp.toPx()))

            val sigPath = Path()
            var sStarted = false
            visSig.forEachIndexed { idx, v ->
                if (v != null) {
                    val y = midY - ((v / maxAbs) * (h * 0.45f)).toFloat()
                    val x = idx * stepX + stepX / 2f
                    if (!sStarted) { sigPath.moveTo(x, y); sStarted = true } else sigPath.lineTo(x, y)
                }
            }
            if (sStarted) drawPath(sigPath, PrimaryGold, style = Stroke(width = 1.4.dp.toPx()))
        }
    }
}
