package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trading.VirtualPosition
import com.example.trading.VirtualTradingViewModel
import com.example.ui.components.LightweightCandlestickChart
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperTradingScreen(
    tradingViewModel: VirtualTradingViewModel = viewModel()
) {
    val state by tradingViewModel.uiState.collectAsStateWithLifecycle()
    var isChartExpanded by remember { mutableStateOf(false) }
    var selectedPortfolioTab by remember { mutableIntStateOf(0) }
    var positionToModify by remember { mutableStateOf<VirtualPosition?>(null) }

    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            kotlinx.coroutines.delay(3500)
            tradingViewModel.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CandlestickChart, contentDescription = "Trading Terminal", tint = PrimaryGold)
                        Column {
                            Text("Virtual Trading Terminal", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Lightweight Charts • $10–$100 Stake Simulator", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceNavy)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AccountSummaryBanner(
                        account = state.account,
                        isLive = state.isMarketLive,
                        speed = state.simulationSpeed,
                        isLiveSynced = state.isLiveRateSynced,
                        onToggleLive = { tradingViewModel.toggleMarketLive() },
                        onCycleSpeed = { tradingViewModel.cycleSpeed() },
                        onStepTick = { tradingViewModel.stepMarketOnce() },
                        onResetAccount = { tradingViewModel.resetAccount() }
                    )
                }

                item {
                    PairQuoteStrip(
                        selectedPair = state.selectedPair,
                        quotes = state.quotes,
                        onSelectPair = { tradingViewModel.selectPair(it) }
                    )
                }

                item {
                    ChartToolsToolbar(
                        selectedTimeframe = state.selectedTimeframe,
                        activeIndicators = state.activeIndicators,
                        activeTool = state.activeDrawingTool,
                        drawingCount = state.currentDrawings.size,
                        onSelectTimeframe = { tradingViewModel.selectTimeframe(it) },
                        onToggleIndicator = { tradingViewModel.toggleIndicator(it) },
                        onSelectTool = { tradingViewModel.selectDrawingTool(it) },
                        onUndoDrawing = { tradingViewModel.undoLastDrawing() },
                        onClearDrawings = { tradingViewModel.clearDrawings() }
                    )
                }

                item {
                    LightweightCandlestickChart(
                        pair = state.selectedPair,
                        timeframe = state.selectedTimeframe,
                        candles = state.candles,
                        quote = state.currentQuote,
                        activeIndicators = state.activeIndicators,
                        activeTool = state.activeDrawingTool,
                        pendingAnchor = state.pendingDrawAnchor,
                        drawings = state.currentDrawings,
                        openPositions = state.openPositions,
                        pendingOrders = state.pendingOrders,
                        isExpanded = isChartExpanded,
                        onToggleExpand = { isChartExpanded = !isChartExpanded },
                        onChartTap = { idx, price -> tradingViewModel.onChartTap(idx, price) }
                    )
                }

                item {
                    OrderTicketCard(
                        pair = state.selectedPair,
                        quote = state.currentQuote,
                        freeCapital = state.account.freeCapital,
                        onPlaceOrder = { dir, type, stake, lev, target, sl, tp ->
                            tradingViewModel.placeOrder(dir, type, stake, lev, target, sl, tp)
                        }
                    )
                }

                // Portfolio Tabs: Positions / Pending Orders / History
                item {
                    val tabs = listOf(
                        "Positions (${state.openPositions.size})",
                        "Orders (${state.pendingOrders.size})",
                        "History (${state.tradeHistory.size})"
                    )
                    TabRow(
                        selectedTabIndex = selectedPortfolioTab,
                        containerColor = SurfaceNavy,
                        contentColor = PrimaryGold,
                        modifier = Modifier.testTag("portfolio_tabs")
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedPortfolioTab == index,
                                onClick = { selectedPortfolioTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        color = if (selectedPortfolioTab == index) PrimaryGold else TextMuted,
                                        fontWeight = if (selectedPortfolioTab == index) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                    }
                }

                when (selectedPortfolioTab) {
                    0 -> {
                        if (state.openPositions.isEmpty()) {
                            item {
                                EmptyPortfolioCard("No open positions. Select a stake ($10–$100) above and execute a BUY or SELL order.")
                            }
                        } else {
                            items(state.openPositions, key = { it.id }) { pos ->
                                OpenPositionCard(
                                    position = pos,
                                    onModifySlTp = { positionToModify = pos },
                                    onClose = { tradingViewModel.closePosition(pos.id) }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (state.pendingOrders.isEmpty()) {
                            item {
                                EmptyPortfolioCard("No pending Limit or Stop orders. Switch Order Ticket to Limit or Stop to place one.")
                            }
                        } else {
                            items(state.pendingOrders, key = { it.id }) { ord ->
                                PendingOrderCard(
                                    order = ord,
                                    onCancel = { tradingViewModel.cancelPendingOrder(ord.id) }
                                )
                            }
                        }
                    }
                    else -> {
                        if (state.tradeHistory.isEmpty()) {
                            item {
                                EmptyPortfolioCard("No closed trades yet. Close an open position or trigger SL/TP to build your track record.")
                            }
                        } else {
                            items(state.tradeHistory, key = { it.id }) { trade ->
                                ClosedTradeCard(trade = trade)
                            }
                        }
                    }
                }
            }

            // Live execution / feedback toast banner
            AnimatedVisibility(
                visible = state.feedbackMessage != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            ) {
                state.feedbackMessage?.let { msg ->
                    Surface(
                        color = CardNavy,
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(msg, color = PrimaryGold, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false))
                            IconButton(
                                onClick = { tradingViewModel.clearFeedback() },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    positionToModify?.let { pos ->
        ModifySlTpDialog(
            position = pos,
            onDismiss = { positionToModify = null },
            onConfirm = { newSl, newTp ->
                tradingViewModel.modifyPositionSlTp(pos.id, newSl, newTp)
                positionToModify = null
            }
        )
    }
}

@Composable
private fun EmptyPortfolioCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
            Text(message, color = TextMuted, fontSize = 12.sp)
        }
    }
}
