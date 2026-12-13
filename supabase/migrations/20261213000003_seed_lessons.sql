-- ============================================================================
-- FOREX ACADEMY - SEED LESSONS
--
-- The academy's authored lessons (11 lessons across 7 modules) with learning
-- objectives and key terminology. Idempotent via deterministic UUIDs.
-- No engagement statistics are seeded; dashboard numbers come from real rows.
-- ============================================================================

insert into public.lessons (
    id, module_id, title, duration_minutes, content_text,
    learning_objectives, key_terminology, order_index
)
values
    (
        '31111111-1111-4111-8111-111111111101',
        '21111111-1111-4111-8111-111111111101',
        'Understanding Currency Pairs & Major Currencies',
        15,
        'Foreign exchange is the decentralised global market where currencies trade against each other. Pairs are quoted with a base currency first and a quote currency second, so EUR/USD at 1.0850 means one euro buys 1.0850 US dollars. The seven majors carry the tightest spreads because they are the most liquid, and the dollar appears on one side of roughly 88% of all trades, which is why dollar liquidity drives short-term volatility across every pair.',
        '["Define base and quote currencies", "Identify major currency pairs", "Understand pip and spread mechanics"]'::jsonb,
        '{"Pip": "Percentage in point: the fourth decimal for most pairs, the second for JPY pairs.", "Spread": "The difference between the bid and the ask price.", "Lot": "Standard unit size equal to 100,000 units of the base currency."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111102',
        '21111111-1111-4111-8111-111111111101',
        'Leverage, Margin & Lot Sizes',
        20,
        'Leverage lets a trader control a position larger than their deposit, and margin is the collateral locked to keep it open. Define risk in currency terms before calculating size: a 1% risk on a $10,000 account is $100, and a 20-pip stop then implies a position that loses $5 per pip, or 0.05 standard lots. Crossing the broker''s stop-out level liquidates positions, so leverage must be sized to survive a losing streak.',
        '["Calculate margin requirements", "Understand leverage ratios", "Size positions from risk per trade"]'::jsonb,
        '{"Margin": "The collateral required to open and maintain a leveraged position.", "Leverage": "Borrowed exposure from a broker that magnifies both profit and loss.", "Stop-out": "The equity level at which a broker closes losing positions."}'::jsonb,
        2
    ),
    (
        '31111111-1111-4111-8111-111111111103',
        '21111111-1111-4111-8111-111111111102',
        'Anatomy of Japanese Candlesticks',
        18,
        'Each candlestick compresses four prices into one shape: open, high, low and close. The body spans open to close and the wicks span the extremes, so a long upper wick shows buyers were rejected. Candle ranges are relative, which is why displacement is judged against recent average true range rather than against how large a single candle looks.',
        '["Identify OHLC components", "Distinguish bullish from bearish candles", "Read wick rejections in context"]'::jsonb,
        '{"Wick": "The line showing the extreme price reached during the period.", "Body": "The range between the open and the close.", "ATR": "Average True Range: the typical size of recent candles."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111104',
        '21111111-1111-4111-8111-111111111102',
        'Engulfing Patterns & Pin Bars',
        25,
        'Engulfing patterns and pin bars only carry weight at a pre-marked level. A bullish engulfing candle closes above the high of the previous bearish candle after price sweeps a support low, and a pin bar rejects a level with a dominant wick. The sequence that matters is liquidity sweep, displacement away from the level, then a retest with a defined invalidation.',
        '["Recognise bullish and bearish engulfing formations", "Trade pin bar rejections at marked zones", "Require confirmation before entry"]'::jsonb,
        '{"Engulfing": "A two-candle pattern where the second body fully covers the first.", "Pin bar": "A single candle with a dominant wick showing rejection.", "Invalidation": "The price level at which the trade idea is proven wrong."}'::jsonb,
        2
    ),
    (
        '31111111-1111-4111-8111-111111111105',
        '21111111-1111-4111-8111-111111111103',
        'Market Structure: BOS & CHoCH',
        30,
        'Market structure is the sequence of swing highs and lows. A Break of Structure continues the prevailing sequence, while a Change of Character is the first break against it and marks a possible reversal. Read structure on the execution timeframe with the higher timeframe supplying the directional bias.',
        '["Map swing highs and lows objectively", "Identify Break of Structure", "Spot Change of Character early"]'::jsonb,
        '{"BOS": "Break of Structure confirming trend continuation.", "CHoCH": "Change of Character: the first counter-trend structural break.", "Bias": "The direction implied by the higher timeframe structure."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111106',
        '21111111-1111-4111-8111-111111111104',
        'Defining a Valid Order Block',
        22,
        'An order block is the last opposing candle before a displacement leg that breaks structure. A valid block caused displacement rather than drift, left an imbalance behind, and sits in premium or discount relative to the dealing range. Blocks formed against the higher-timeframe bias are lower probability and should be filtered out.',
        '["Mark order blocks from displacement legs", "Use imbalance as confirmation", "Filter blocks by dealing range"]'::jsonb,
        '{"Displacement": "An aggressive impulse leg that breaks structure.", "Imbalance": "A price gap left by one-sided execution.", "Dealing range": "The swing high to swing low used to define premium and discount."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111107',
        '21111111-1111-4111-8111-111111111105',
        'Liquidity Sweeps and Stop Runs',
        24,
        'Retail stops cluster above equal highs and below equal lows because those levels look obvious. A sweep takes that liquidity and then fails to hold, which is the tell that the move was engineered rather than impulsive. The tradeable event is the failure: price reclaims the swept level and displaces back into the range.',
        '["Identify equal highs and lows", "Distinguish a sweep from a genuine breakout", "Trade the reclaim after a sweep"]'::jsonb,
        '{"Liquidity pool": "Resting orders clustered at an obvious level.", "Sweep": "A move that trades through a level then reverses.", "Reclaim": "Price closing back inside the prior range."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111108',
        '21111111-1111-4111-8111-111111111106',
        'Position Sizing from Fixed Risk',
        20,
        'Position size is an output, not an input. Start from equity, choose a fixed risk fraction, measure the stop distance from structure, then solve for lot size. Equity of $5,000 at 1% risk is $50, so a 25-pip structural stop allows $2 per pip, or 0.02 standard lots. Constant risk makes trades comparable and keeps a losing streak survivable.',
        '["Compute risk in account currency", "Convert a stop distance into lot size", "Keep risk constant across setups"]'::jsonb,
        '{"Risk fraction": "The share of equity risked on one trade.", "Stop distance": "Pips between entry and invalidation.", "Lot size": "The position quantity derived from risk and stop distance."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111109',
        '21111111-1111-4111-8111-111111111106',
        'Drawdown Control and Recovery Math',
        22,
        'Losses compound asymmetrically: a 50% drawdown requires a 100% gain to recover. That is why limiting drawdown depth matters more than maximising any single winner. Practical controls are a daily loss limit, a weekly loss limit, a cap on concurrent positions and a mandatory review after three consecutive losses.',
        '["Calculate recovery requirements after drawdown", "Set daily and weekly loss limits", "Implement a consecutive-loss circuit breaker"]'::jsonb,
        '{"Drawdown": "The peak-to-trough decline in account equity.", "Circuit breaker": "A rule that stops trading after a defined loss condition.", "Recovery ratio": "The gain required to return to the prior equity high."}'::jsonb,
        2
    ),
    (
        '31111111-1111-4111-8111-111111111110',
        '21111111-1111-4111-8111-111111111107',
        'The Trading Plan and Pre-Market Routine',
        18,
        'A trading plan states which setups you take, on which instruments and timeframes, with what risk, and what disqualifies a trade. The pre-market routine checks the economic calendar, marks higher-timeframe levels and writes down the conditions that would make you stand aside. If the plan cannot be expressed as a checklist it cannot be executed under pressure.',
        '["Write a checklist for one setup", "Build a pre-market routine", "Define no-trade conditions"]'::jsonb,
        '{"Trading plan": "Written rules covering setups, risk and disqualifiers.", "Economic calendar": "Scheduled data releases that move volatility.", "No-trade condition": "A predefined reason to skip the session."}'::jsonb,
        1
    ),
    (
        '31111111-1111-4111-8111-111111111111',
        '21111111-1111-4111-8111-111111111107',
        'Journaling and Post-Trade Review',
        20,
        'A journal is only useful if it captures the decision, not just the outcome. Log the setup, the reason for entry, the risk, the execution quality and the emotional state, then review weekly grouped by setup and session. The pattern that emerges shows which conditions you execute well in, which is the only evidence worth scaling.',
        '["Record the decision behind each trade", "Review performance by setup and session", "Separate process quality from outcome"]'::jsonb,
        '{"Process quality": "Whether the trade followed the plan, independent of profit.", "Sample size": "The number of trades needed before a conclusion is meaningful.", "Expectancy": "Average result per trade across a series."}'::jsonb,
        2
    )
on conflict (id) do update set
    module_id = excluded.module_id,
    title = excluded.title,
    duration_minutes = excluded.duration_minutes,
    content_text = excluded.content_text,
    learning_objectives = excluded.learning_objectives,
    key_terminology = excluded.key_terminology,
    order_index = excluded.order_index;
