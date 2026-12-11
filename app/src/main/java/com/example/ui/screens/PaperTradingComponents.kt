package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trading.*
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AccountSummaryBanner(
    account: TradingAccountState,
    isLive: Boolean,
    speed: Int,
    isLiveSynced: Boolean,
    onToggleLive: () -> Unit,
    onCycleSpeed: () -> Unit,
    onStepTick: () -> Unit,
    onResetAccount: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DEMO EQUITY", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Surface(
                            color = if (isLiveSynced) AccentGreen.copy(alpha = 0.2f) else PrimaryGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (isLiveSynced) "ECB LIVE ANCHOR" else "SIMULATED FEED",
                                color = if (isLiveSynced) AccentGreen else PrimaryGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "$${"%,.2f".format(account.equity)}",
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = onToggleLive,
                        modifier = Modifier.size(36.dp).testTag("market_play_pause"),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isLive) AccentGreen.copy(alpha = 0.2f) else CardNavy
                        )
                    ) {
                        Icon(
                            imageVector = if (isLive) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isLive) "Pause Market" else "Resume Market",
                            tint = if (isLive) AccentGreen else PrimaryGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!isLive) {
                        FilledTonalIconButton(
                            onClick = onStepTick,
                            modifier = Modifier.size(36.dp).testTag("market_step_tick"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = CardNavy)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next Candle Tick", tint = TextWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCycleSpeed)
                            .testTag("market_speed_btn"),
                        color = CardNavy
                    ) {
                        Text(
                            text = "${speed}x",
                            color = PrimaryGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    IconButton(
                        onClick = onResetAccount,
                        modifier = Modifier.size(36.dp).testTag("reset_demo_account")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset $10k Demo", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardNavy.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCell("Balance", "$${"%,.2f".format(account.balance)}", TextWhite)
                MetricCell(
                    "Floating P&L",
                    "${if (account.unrealizedPnl >= 0) "+" else ""}$${"%.2f".format(account.unrealizedPnl)}",
                    if (account.unrealizedPnl >= 0) AccentGreen else AccentRed
                )
                MetricCell("Free Cap.", "$${"%,.2f".format(account.freeCapital)}", TextWhite)
                MetricCell("Win Rate", "${"%.0f".format(account.winRate)}%", PrimaryGold)
            }
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun PairQuoteStrip(
    selectedPair: ForexPair,
    quotes: Map<ForexPair, PairQuote>,
    onSelectPair: (ForexPair) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ForexPair.entries.forEach { pair ->
            val quote = quotes[pair]
            val selected = pair == selectedPair
            val pct = quote?.changePercent ?: 0.0
            val pctColor = if (pct >= 0) AccentGreen else AccentRed
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPair(pair) }
                    .border(
                        width = 1.dp,
                        color = if (selected) PrimaryGold else CardNavy,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .testTag("pair_chip_${pair.name}"),
                color = if (selected) CardNavy else SurfaceNavy
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(pair.symbol, color = if (selected) PrimaryGold else TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("${if (pct >= 0) "+" else ""}${"%.2f".format(pct)}%", color = pctColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = quote?.let { pair.formatPrice(it.mid) } ?: pair.formatPrice(pair.basePrice),
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ChartToolsToolbar(
    selectedTimeframe: Timeframe,
    activeIndicators: Set<ChartIndicator>,
    activeTool: DrawingTool,
    drawingCount: Int,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleIndicator: (ChartIndicator) -> Unit,
    onSelectTool: (DrawingTool) -> Unit,
    onUndoDrawing: () -> Unit,
    onClearDrawings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Timeframes + Indicators Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Timeframe.entries.forEach { tf ->
                val selected = tf == selectedTimeframe
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectTimeframe(tf) }
                        .testTag("tf_${tf.label}"),
                    color = if (selected) PrimaryGold else SurfaceNavy
                ) {
                    Text(
                        text = tf.label,
                        color = if (selected) DarkNavy else TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Box(modifier = Modifier.width(1.dp).height(20.dp).background(CardNavy))

            ChartIndicator.entries.forEach { ind ->
                val active = ind in activeIndicators
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleIndicator(ind) }
                        .border(1.dp, if (active) AccentGreen else CardNavy, RoundedCornerShape(6.dp))
                        .testTag("ind_${ind.name}"),
                    color = if (active) AccentGreen.copy(alpha = 0.2f) else SurfaceNavy
                ) {
                    Text(
                        text = ind.label,
                        color = if (active) AccentGreen else TextMuted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Drawing Tools Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tools:", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            DrawingTool.entries.forEach { tool ->
                val active = tool == activeTool
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectTool(tool) }
                        .border(1.dp, if (active) PrimaryGold else CardNavy, RoundedCornerShape(6.dp))
                        .testTag("tool_${tool.name}"),
                    color = if (active) PrimaryGold.copy(alpha = 0.2f) else SurfaceNavy
                ) {
                    Text(
                        text = tool.label,
                        color = if (active) PrimaryGold else TextWhite,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            if (drawingCount > 0) {
                IconButton(
                    onClick = onUndoDrawing,
                    modifier = Modifier.size(30.dp).testTag("undo_drawing")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Drawing", tint = PrimaryGold, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    onClick = onClearDrawings,
                    modifier = Modifier.size(30.dp).testTag("clear_drawings")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Drawings", tint = AccentRed, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun OrderTicketCard(
    pair: ForexPair,
    quote: PairQuote?,
    freeCapital: Double,
    onPlaceOrder: (
        direction: TradeDirection,
        orderType: OrderType,
        stakeUsd: Double,
        leverage: Int,
        targetPrice: Double?,
        stopLoss: Double?,
        takeProfit: Double?
    ) -> Unit
) {
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var direction by remember { mutableStateOf(TradeDirection.BUY) }
    var stakeAmount by remember { mutableFloatStateOf(25f) } // $10 to $100 stake
    var leverage by remember { mutableIntStateOf(50) }
    var targetPriceText by remember(pair, orderType) {
        mutableStateOf(quote?.let { pair.formatPrice(it.mid) } ?: pair.formatPrice(pair.basePrice))
    }
    var slPips by remember { mutableStateOf<Int?>(20) }
    var tpPips by remember { mutableStateOf<Int?>(40) }

    val bid = quote?.bid ?: (pair.basePrice - pair.spreadPrice() / 2.0)
    val ask = quote?.ask ?: (pair.basePrice + pair.spreadPrice() / 2.0)
    val entryPrice = if (orderType == OrderType.MARKET) {
        if (direction == TradeDirection.BUY) ask else bid
    } else {
        targetPriceText.toDoubleOrNull() ?: if (direction == TradeDirection.BUY) ask else bid
    }

    val computedSl = slPips?.let { pips ->
        if (direction == TradeDirection.BUY) entryPrice - pips * pair.pipSize else entryPrice + pips * pair.pipSize
    }
    val computedTp = tpPips?.let { pips ->
        if (direction == TradeDirection.BUY) entryPrice + pips * pair.pipSize else entryPrice - pips * pair.pipSize
    }

    val roundedStake = ((stakeAmount / 5f).roundToInt() * 5).coerceIn(10, 100).toDouble()
    val notional = roundedStake * leverage
    val estRiskUsd = computedSl?.let { sl ->
        roundedStake * leverage * (abs(entryPrice - sl) / entryPrice)
    }
    val estRewardUsd = computedTp?.let { tp ->
        roundedStake * leverage * (abs(tp - entryPrice) / entryPrice)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Ticket • ${pair.symbol}", color = PrimaryGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Spread: ${"%.1f".format(pair.spreadPips)} pips", color = TextMuted, fontSize = 11.sp)
            }

            // Order Type Tabs: Market / Limit / Stop
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OrderType.entries.forEach { ot ->
                    val selected = orderType == ot
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                orderType = ot
                                val defaultTarget = if (ot == OrderType.LIMIT) {
                                    if (direction == TradeDirection.BUY) ask - 15 * pair.pipSize else bid + 15 * pair.pipSize
                                } else {
                                    if (direction == TradeDirection.BUY) ask + 15 * pair.pipSize else bid - 15 * pair.pipSize
                                }
                                targetPriceText = pair.formatPrice(defaultTarget)
                            }
                            .testTag("order_type_${ot.name}"),
                        color = if (selected) PrimaryGold else CardNavy
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(ot.label, color = if (selected) DarkNavy else TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Buy / Sell Buttons with live Ask / Bid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { direction = TradeDirection.BUY },
                    modifier = Modifier.weight(1f).testTag("direction_buy_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (direction == TradeDirection.BUY) AccentGreen else CardNavy
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BUY / LONG", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(pair.formatPrice(ask), color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                    }
                }
                Button(
                    onClick = { direction = TradeDirection.SELL },
                    modifier = Modifier.weight(1f).testTag("direction_sell_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (direction == TradeDirection.SELL) AccentRed else CardNavy
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SELL / SHORT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(pair.formatPrice(bid), color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                    }
                }
            }

            // Target Price for Limit / Stop orders
            if (orderType != OrderType.MARKET) {
                OutlinedTextField(
                    value = targetPriceText,
                    onValueChange = { targetPriceText = it },
                    label = { Text("${orderType.label} Target Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pending_target_price_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGold,
                        unfocusedBorderColor = CardNavy,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedLabelColor = PrimaryGold,
                        unfocusedLabelColor = TextMuted
                    )
                )
            }

            // Stake ($10 - $100) Quick Presets + Slider
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Stake Amount ($10 – $100)", color = TextMuted, fontSize = 12.sp)
                    Text(
                        text = "$${roundedStake.toInt()}  (Pos: $${"%,.0f".format(notional)})",
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 25, 50, 75, 100).forEach { preset ->
                        val active = roundedStake.toInt() == preset
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { stakeAmount = preset.toFloat() }
                                .testTag("stake_preset_$preset"),
                            color = if (active) PrimaryGold else CardNavy
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text("$$preset", color = if (active) DarkNavy else TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Slider(
                    value = stakeAmount,
                    onValueChange = { stakeAmount = it },
                    valueRange = 10f..100f,
                    steps = 17,
                    modifier = Modifier.testTag("stake_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = PrimaryGold,
                        activeTrackColor = PrimaryGold,
                        inactiveTrackColor = CardNavy
                    )
                )
            }

            // Leverage Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Leverage", color = TextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 50, 100, 200).forEach { lev ->
                        val active = leverage == lev
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { leverage = lev }
                                .testTag("lev_$lev"),
                            color = if (active) PrimaryGold else CardNavy
                        ) {
                            Text(
                                text = "${lev}x",
                                color = if (active) DarkNavy else TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Stop Loss & Take Profit Pip Presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Stop Loss (SL)", color = TextMuted, fontSize = 11.sp)
                    Text(
                        text = computedSl?.let { "${pair.formatPrice(it)} (-$${"%.2f".format(estRiskUsd ?: 0.0)})" } ?: "None",
                        color = AccentRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to "Off", 15 to "15p", 20 to "20p", 35 to "35p", 50 to "50p").forEach { (pips, label) ->
                        val active = slPips == pips
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { slPips = pips },
                            color = if (active) AccentRed.copy(alpha = 0.25f) else CardNavy
                        ) {
                            Box(modifier = Modifier.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (active) AccentRed else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Take Profit (TP)", color = TextMuted, fontSize = 11.sp)
                    Text(
                        text = computedTp?.let { "${pair.formatPrice(it)} (+$${"%.2f".format(estRewardUsd ?: 0.0)})" } ?: "None",
                        color = AccentGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to "Off", 20 to "20p", 40 to "40p", 60 to "60p", 100 to "100p").forEach { (pips, label) ->
                        val active = tpPips == pips
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { tpPips = pips },
                            color = if (active) AccentGreen.copy(alpha = 0.25f) else CardNavy
                        ) {
                            Box(modifier = Modifier.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Text(label, color = if (active) AccentGreen else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // R:R Summary + Execute Button
            if (slPips != null && tpPips != null && slPips!! > 0) {
                val rr = tpPips!!.toDouble() / slPips!!.toDouble()
                Text(
                    text = "Risk : Reward = 1 : ${"%.1f".format(rr)}  •  Free Capital: $${"%,.2f".format(freeCapital)}",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = {
                    val target = if (orderType == OrderType.MARKET) null else targetPriceText.toDoubleOrNull()
                    onPlaceOrder(direction, orderType, roundedStake, leverage, target, computedSl, computedTp)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("execute_paper_trade_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (direction == TradeDirection.BUY) AccentGreen else AccentRed
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                val actionLabel = if (orderType == OrderType.MARKET) {
                    "Execute ${direction.name} • $${roundedStake.toInt()} Stake"
                } else {
                    "Place ${direction.name} ${orderType.label} • $${roundedStake.toInt()} Stake"
                }
                Text(actionLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun OpenPositionCard(
    position: VirtualPosition,
    onModifySlTp: () -> Unit,
    onClose: () -> Unit
) {
    val pnlColor = if (position.unrealizedPnl >= 0) AccentGreen else AccentRed
    val dirColor = if (position.direction == TradeDirection.BUY) AccentGreen else AccentRed

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardNavy),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = dirColor.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            position.direction.name,
                            color = dirColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(position.pair.symbol, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("$${position.stakeUsd.toInt()} • ${position.leverage}x", color = TextMuted, fontSize = 11.sp)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (position.unrealizedPnl >= 0) "+" else ""}$${"%.2f".format(position.unrealizedPnl)}",
                        color = pnlColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${if (position.pipsPnl >= 0) "+" else ""}${"%.1f".format(position.pipsPnl)} pips (${"%.1f".format(position.roePercent)}%)",
                        color = pnlColor,
                        fontSize = 10.sp
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Entry: ${position.pair.formatPrice(position.entryPrice)}", color = TextMuted, fontSize = 11.sp)
                Text("Mark: ${position.pair.formatPrice(position.currentPrice)}", color = TextWhite, fontSize = 11.sp)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "SL: ${position.stopLoss?.let { position.pair.formatPrice(it) } ?: "None"}",
                    color = if (position.stopLoss != null) AccentRed else TextMuted,
                    fontSize = 11.sp
                )
                Text(
                    text = "TP: ${position.takeProfit?.let { position.pair.formatPrice(it) } ?: "None"}",
                    color = if (position.takeProfit != null) AccentGreen else TextMuted,
                    fontSize = 11.sp
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onModifySlTp,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Modify SL/TP", fontSize = 12.sp)
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Close Trade", color = DarkNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun PendingOrderCard(order: PendingOrder, onCancel: () -> Unit) {
    val dirColor = if (order.direction == TradeDirection.BUY) AccentGreen else AccentRed
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardNavy),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${order.direction.name} ${order.orderType.label}", color = dirColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(order.pair.symbol, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Text(
                    text = "Trigger @ ${order.pair.formatPrice(order.targetPrice)} • $${order.stakeUsd.toInt()} (${order.leverage}x)",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Cancel", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ClosedTradeCard(trade: ClosedTrade) {
    val pnlColor = if (trade.realizedPnl >= 0) AccentGreen else AccentRed
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${trade.direction.name} ${trade.pair.symbol} ($${trade.stakeUsd.toInt()})", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    text = "${if (trade.realizedPnl >= 0) "+" else ""}$${"%.2f".format(trade.realizedPnl)}",
                    color = pnlColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${trade.pair.formatPrice(trade.entryPrice)} → ${trade.pair.formatPrice(trade.exitPrice)}", color = TextMuted, fontSize = 11.sp)
                Text("${trade.closeReason.label} • ${trade.closedAtLabel}", color = PrimaryGold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun ModifySlTpDialog(
    position: VirtualPosition,
    onDismiss: () -> Unit,
    onConfirm: (newSl: Double?, newTp: Double?) -> Unit
) {
    var slText by remember { mutableStateOf(position.stopLoss?.let { position.pair.formatPrice(it) }.orEmpty()) }
    var tpText by remember { mutableStateOf(position.takeProfit?.let { position.pair.formatPrice(it) }.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceNavy,
        title = { Text("Modify ${position.pair.symbol} SL / TP", color = PrimaryGold, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Entry: ${position.pair.formatPrice(position.entryPrice)}  •  Mark: ${position.pair.formatPrice(position.currentPrice)}", color = TextMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = slText,
                    onValueChange = { slText = it },
                    label = { Text("Stop Loss Price (blank to clear)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = tpText,
                    onValueChange = { tpText = it },
                    label = { Text("Take Profit Price (blank to clear)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(slText.toDoubleOrNull(), tpText.toDoubleOrNull()) },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold)
            ) {
                Text("Save", color = DarkNavy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        }
    )
}
